package com.student.studentscoresystem;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.student.studentscoresystem.entity.PovertyActivity;
import com.student.studentscoresystem.entity.PovertyGrade;
import com.student.studentscoresystem.entity.ScoreApply;
import com.student.studentscoresystem.entity.SysUser;
import com.student.studentscoresystem.mapper.PovertyActivityMapper;
import com.student.studentscoresystem.mapper.PovertyGradeMapper;
import com.student.studentscoresystem.mapper.ScoreApplyMapper;
import com.student.studentscoresystem.mapper.SysUserMapper;
import com.student.studentscoresystem.service.PovertyCenterPermissionService;
import com.student.studentscoresystem.service.PovertyCenterService;
import com.student.studentscoresystem.vo.PovertyGradeRankVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 贫困生管理：导入与排名测试。
 */
class PovertyCenterServiceTest {

    private static final Long USER_ID = 500L;

    private static final Long STUDENT_A_ID = 201L;

    private static final Long STUDENT_B_ID = 202L;

    private SysUserMapper sysUserMapper;

    private PovertyActivityMapper activityMapper;

    private PovertyGradeMapper gradeMapper;

    private ScoreApplyMapper scoreApplyMapper;

    private PovertyCenterService service;

    @BeforeAll
    static void initTableInfo() {

        initTableInfo(SysUser.class);
        initTableInfo(PovertyActivity.class);
        initTableInfo(PovertyGrade.class);
        initTableInfo(ScoreApply.class);
    }

    private static void initTableInfo(Class<?> entity) {

        if (TableInfoHelper.getTableInfo(entity) != null) {
            return;
        }

        MapperBuilderAssistant assistant =
                new MapperBuilderAssistant(
                        new MybatisConfiguration(),
                        ""
                );

        assistant.setCurrentNamespace(SysUserMapper.class.getName());

        TableInfoHelper.initTableInfo(assistant, entity);
    }

    @BeforeEach
    void setUp() {

        sysUserMapper = mock(SysUserMapper.class);
        activityMapper = mock(PovertyActivityMapper.class);
        gradeMapper = mock(PovertyGradeMapper.class);
        scoreApplyMapper = mock(ScoreApplyMapper.class);

        service = new PovertyCenterService(
                sysUserMapper,
                activityMapper,
                gradeMapper,
                scoreApplyMapper,
                mock(PovertyCenterPermissionService.class)
        );

        when(sysUserMapper.selectOne(any())).thenAnswer(invocation -> {

            String studentNo = firstNameOf(invocation.getArgument(0));

            if ("20240001".equals(studentNo)) {
                return student(STUDENT_A_ID, "20240001", "张一");
            }

            if ("20240002".equals(studentNo)) {
                return student(STUDENT_B_ID, "20240002", "张二");
            }

            return null;
        });

        when(activityMapper.selectCount(
                ArgumentMatchers.<Wrapper<PovertyActivity>>any()
        )).thenReturn(0L);

        when(activityMapper.insert(any(PovertyActivity.class))).thenReturn(1);

        when(gradeMapper.insert(any(PovertyGrade.class))).thenReturn(1);
        when(gradeMapper.updateById(any(PovertyGrade.class))).thenReturn(1);
    }

    @Test
    void importStudentsMarksPovertyLevels() {

        Map<String, Object> result =
                service.importStudents(
                        USER_ID,
                        excel(
                                new String[]{
                                        "序号", "姓名", "学号", "性别",
                                        "专业", "班级", "原认定等级"
                                },
                                new String[]{
                                        "1", "张一", "20240001", "男",
                                        "计算机科学与技术", "2025级1班", "困难"
                                },
                                new String[]{
                                        "2", "张二", "20240002", "女",
                                        "计算机科学与技术", "2025级1班", "特殊困难"
                                }
                        ),
                        true
                );

        assertEquals(2, result.get("successCount"));
        assertEquals(0, result.get("failCount"));
        assertEquals(1, result.get("hardCount"));
        assertEquals(1, result.get("specialCount"));
        assertEquals("replace", result.get("mode"));

        verify(sysUserMapper, times(2)).update(any(), any());
    }

    @Test
    void importStudentsReplaceModeClearsStudentsNotInList() {

        SysUser removed = student(999L, "20240009", "张九");

        when(sysUserMapper.selectList(
                ArgumentMatchers.<Wrapper<SysUser>>any()
        )).thenReturn(List.of(removed));

        Map<String, Object> result =
                service.importStudents(
                        USER_ID,
                        excel(
                                new String[]{"姓名", "学号", "原认定等级"},
                                new String[]{"张一", "20240001", "困难"}
                        ),
                        true
                );

        assertEquals(1, result.get("successCount"));
        assertEquals(1, result.get("clearedCount"));

        /* 1 次写入本次名单 + 1 次取消名单外学生 */
        verify(sysUserMapper, times(2)).update(any(), any());
    }

    @Test
    void importStudentsAppendModeKeepsOthers() {

        SysUser kept = student(999L, "20240009", "张九");

        when(sysUserMapper.selectList(
                ArgumentMatchers.<Wrapper<SysUser>>any()
        )).thenReturn(List.of(kept));

        Map<String, Object> result =
                service.importStudents(
                        USER_ID,
                        excel(
                                new String[]{"姓名", "学号", "原认定等级"},
                                new String[]{"张一", "20240001", "困难"}
                        ),
                        false
                );

        assertEquals(1, result.get("successCount"));
        assertEquals(0, result.get("clearedCount"));
        assertEquals("append", result.get("mode"));

        verify(sysUserMapper, times(1)).update(any(), any());
    }

    @Test
    void updateStudentLevelChangesLevel() {

        when(sysUserMapper.selectById(201L))
                .thenReturn(student(201L, "20240001", "张一"));

        Map<String, Object> result =
                service.updateStudentLevel(USER_ID, 201L, 2);

        assertEquals(2, result.get("povertyLevel"));
        assertEquals("特殊困难", result.get("povertyLevelText"));

        verify(sysUserMapper).update(any(), any());
    }

    @Test
    void updateStudentLevelRejectsIllegalLevel() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.updateStudentLevel(USER_ID, 201L, 3)
        );
    }

    @Test
    void removeStudentClearsPovertyFlag() {

        when(sysUserMapper.selectById(201L))
                .thenReturn(student(201L, "20240001", "张一"));

        Map<String, Object> result =
                service.removeStudent(USER_ID, 201L);

        assertTrue(
                String.valueOf(result.get("message"))
                        .contains("已从困难学生名单中移除")
        );

        verify(sysUserMapper).update(any(), any());
    }

    @Test
    void removeStudentRejectsStudentNotInList() {

        SysUser normal = student(201L, "20240001", "张一");

        normal.setPovertyStatus((short) 0);

        when(sysUserMapper.selectById(201L)).thenReturn(normal);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.removeStudent(USER_ID, 201L)
        );
    }

    @Test
    void importStudentsRejectsNameMismatch() {

        Map<String, Object> result =
                service.importStudents(
                        USER_ID,
                        excel(
                                new String[]{"姓名", "学号", "原认定等级"},
                                new String[]{"张三", "20240001", "困难"}
                        ),
                        true
                );

        assertEquals(0, result.get("successCount"));
        assertEquals(1, result.get("failCount"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> errors =
                (List<Map<String, Object>>) result.get("errors");

        assertTrue(
                String.valueOf(errors.get(0).get("message"))
                        .contains("学号与姓名不一致")
        );
    }

    @Test
    void importActivitiesSavesMatchedStudent() {

        Map<String, Object> result =
                service.importActivities(
                        USER_ID,
                        excel(
                                new String[]{
                                        "学号", "姓名", "班级", "时间",
                                        "活动名称", "备注"
                                },
                                new String[]{
                                        "20240001", "张一", "2025级1班",
                                        "2026.10.22", "程序设计大赛", ""
                                },
                                new String[]{
                                        "20249999", "无名", "2025级1班",
                                        "2026.10.22", "程序设计大赛", ""
                                }
                        )
                );

        assertEquals(1, result.get("successCount"));
        assertEquals(1, result.get("failCount"));

        ArgumentCaptor<PovertyActivity> captor =
                ArgumentCaptor.forClass(PovertyActivity.class);

        verify(activityMapper).insert(captor.capture());

        PovertyActivity saved = captor.getValue();

        assertEquals("20240001", saved.getStudentNo());
        assertEquals(STUDENT_A_ID, saved.getStudentId());
        assertEquals("程序设计大赛", saved.getActivityName());
        assertEquals(LocalDate.of(2026, 10, 22), saved.getActivityDate());
        assertEquals(USER_ID, saved.getImporterId());
    }

    @Test
    void importGradesInsertsNewRow() {

        Map<String, Object> result =
                service.importGrades(
                        USER_ID,
                        excel(
                                new String[]{
                                        "学号", "姓名", "班级", "专业",
                                        "学期", "学习成绩", "综测成绩"
                                },
                                new String[]{
                                        "20240001", "张一", "2025级1班",
                                        "计算机科学与技术",
                                        "2025-2026-1", "88.5", "92"
                                }
                        )
                );

        assertEquals(1, result.get("successCount"));
        assertEquals(1, result.get("insertCount"));

        ArgumentCaptor<PovertyGrade> captor =
                ArgumentCaptor.forClass(PovertyGrade.class);

        verify(gradeMapper).insert(captor.capture());

        PovertyGrade saved = captor.getValue();

        assertEquals("2025-2026-1", saved.getSemester());
        assertEquals(0, new BigDecimal("88.5").compareTo(saved.getStudyScore()));
        assertEquals(0, new BigDecimal("92").compareTo(saved.getComprehensiveScore()));
    }

    @Test
    void importGradesSavesImportedRanks() {

        service.importGrades(
                USER_ID,
                excel(
                        new String[]{
                                "学号", "姓名", "班级", "专业", "学期",
                                "学习成绩", "学习-班级排名", "学习-专业排名",
                                "综测成绩", "综测-班级排名", "综测-专业排名"
                        },
                        new String[]{
                                "20240001", "张一", "2025级1班",
                                "计算机科学与技术", "2025-2026-1",
                                "88.5", "3/42", "5",
                                "92", "8", "12/180"
                        }
                )
        );

        ArgumentCaptor<PovertyGrade> captor =
                ArgumentCaptor.forClass(PovertyGrade.class);

        verify(gradeMapper).insert(captor.capture());

        PovertyGrade saved = captor.getValue();

        assertEquals(3, saved.getClassRankStudy());
        assertEquals(42, saved.getClassSizeStudy());
        assertEquals(5, saved.getMajorRankStudy());
        assertNull(saved.getMajorSizeStudy());
        assertEquals(8, saved.getClassRankComprehensive());
        assertEquals(12, saved.getMajorRankComprehensive());
        assertEquals(180, saved.getMajorSizeComprehensive());
    }

    @Test
    void listGradesPrefersImportedRanksOverCalculated() {

        PovertyGrade first = grade(
                1L, "20240001", "张一",
                "2025级1班", "计算机科学与技术",
                "70", "60"
        );

        first.setClassRankStudy(9);
        first.setClassSizeStudy(50);

        PovertyGrade second = grade(
                2L, "20240002", "张二",
                "2025级1班", "计算机科学与技术",
                "90", "95"
        );

        when(gradeMapper.selectList(
                ArgumentMatchers.<Wrapper<PovertyGrade>>any()
        )).thenReturn(List.of(first, second));

        when(sysUserMapper.selectList(
                ArgumentMatchers.<Wrapper<SysUser>>any()
        )).thenReturn(List.of(
                student(STUDENT_A_ID, "20240001", "张一"),
                student(STUDENT_B_ID, "20240002", "张二")
        ));

        List<PovertyGradeRankVO> list =
                service.listGrades(USER_ID, "2025-2026-1", null);

        assertEquals(2, list.size());

        PovertyGradeRankVO firstRow = list.stream()
                .filter(item -> "20240001".equals(item.getStudentNo()))
                .findFirst()
                .orElseThrow();

        /* 导入的 9/50 优先于系统计算的 2/2 */
        assertEquals(9, firstRow.getClassRankStudy());
        assertEquals(50, firstRow.getClassSizeStudy());

        /* 未导入的排名仍然由系统计算 */
        assertEquals(2, firstRow.getClassRankComprehensive());
    }

    @Test
    void listGradesComputesClassAndMajorRanks() {

        PovertyGrade first = grade(
                1L, "20240001", "张一",
                "2025级1班", "计算机科学与技术",
                "90", "70"
        );

        PovertyGrade second = grade(
                2L, "20240002", "张二",
                "2025级1班", "计算机科学与技术",
                "80", "85"
        );

        PovertyGrade third = grade(
                3L, "20240003", "张三",
                "2025级1班", "计算机科学与技术",
                "80", "60"
        );

        when(gradeMapper.selectList(
                ArgumentMatchers.<Wrapper<PovertyGrade>>any()
        )).thenReturn(List.of(first, second, third));

        when(sysUserMapper.selectList(
                ArgumentMatchers.<Wrapper<SysUser>>any()
        )).thenReturn(List.of(
                student(STUDENT_A_ID, "20240001", "张一"),
                student(STUDENT_B_ID, "20240002", "张二")
        ));

        List<PovertyGradeRankVO> list =
                service.listGrades(USER_ID, "2025-2026-1", null);

        /* 只有困难学生出现在结果里 */
        assertEquals(2, list.size());

        PovertyGradeRankVO top = list.get(0);

        assertEquals("20240001", top.getStudentNo());
        assertEquals(1, top.getClassRankStudy());
        assertEquals(1, top.getMajorRankStudy());
        assertEquals(3, top.getClassSizeStudy());
        assertEquals(2, top.getClassRankComprehensive());
        assertEquals(3, top.getClassSizeComprehensive());

        PovertyGradeRankVO secondRow = list.get(1);

        assertEquals("20240002", secondRow.getStudentNo());
        assertEquals(2, secondRow.getClassRankStudy());
        assertEquals(1, secondRow.getClassRankComprehensive());
        assertEquals(1, secondRow.getMajorRankComprehensive());
    }

    @Test
    void deleteGradesBySemesterRemovesRows() {

        when(gradeMapper.selectCount(
                ArgumentMatchers.<Wrapper<PovertyGrade>>any()
        )).thenReturn(5L);

        when(gradeMapper.delete(
                ArgumentMatchers.<Wrapper<PovertyGrade>>any()
        )).thenReturn(5);

        Map<String, Object> result =
                service.deleteGradesBySemester(USER_ID, "2025-2026-1");

        assertEquals(5, result.get("deletedCount"));
        assertEquals("2025-2026-1", result.get("semester"));

        verify(gradeMapper).delete(
                ArgumentMatchers.<Wrapper<PovertyGrade>>any()
        );
    }

    @Test
    void deleteGradesBySemesterRejectsBlankSemester() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.deleteGradesBySemester(USER_ID, " ")
        );
    }

    @Test
    void appendActivityAddsRowsToGivenActivity() {

        Map<String, Object> result =
                service.appendActivity(
                        USER_ID,
                        "程序设计大赛",
                        "2026-10-22",
                        excel(
                                new String[]{"学号", "姓名", "班级"},
                                new String[]{"20240001", "张一", "2025级1班"}
                        )
                );

        assertEquals(1, result.get("successCount"));

        ArgumentCaptor<PovertyActivity> captor =
                ArgumentCaptor.forClass(PovertyActivity.class);

        verify(activityMapper).insert(captor.capture());

        PovertyActivity saved = captor.getValue();

        assertEquals("程序设计大赛", saved.getActivityName());
        assertEquals(LocalDate.of(2026, 10, 22), saved.getActivityDate());
        assertEquals("20240001", saved.getStudentNo());
    }

    @Test
    void deleteActivityRemovesRecord() {

        PovertyActivity record = new PovertyActivity();

        record.setId(5L);
        record.setRealName("张一");
        record.setActivityName("程序设计大赛");

        when(activityMapper.selectById(5L)).thenReturn(record);
        when(activityMapper.deleteById(5L)).thenReturn(1);

        Map<String, Object> result =
                service.deleteActivity(USER_ID, 5L);

        assertTrue(
                String.valueOf(result.get("message"))
                        .contains("参与记录已删除")
        );

        verify(activityMapper).deleteById(5L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listAwardsFiltersByProjectType() {

        when(sysUserMapper.selectList(
                ArgumentMatchers.<Wrapper<SysUser>>any()
        )).thenReturn(List.of(
                student(STUDENT_A_ID, "20240001", "张一")
        ));

        when(scoreApplyMapper.selectList(
                ArgumentMatchers.<Wrapper<ScoreApply>>any()
        )).thenReturn(List.of());

        service.listAwards(USER_ID, null, "RESEARCH");

        ArgumentCaptor<Wrapper> captor =
                ArgumentCaptor.forClass(Wrapper.class);

        verify(scoreApplyMapper).selectList(captor.capture());

        AbstractWrapper<?, ?, ?> wrapper =
                (AbstractWrapper<?, ?, ?>) captor.getValue();

        wrapper.getSqlSegment();

        java.util.Collection<Object> params =
                wrapper.getParamNameValuePairs().values();

        assertTrue(params.contains("RESEARCH"));
        assertTrue(params.contains("CERTIFICATE"));
    }

    /* =====================================================
     * 工具
     * ===================================================== */

    private SysUser student(Long id, String studentNo, String realName) {

        SysUser user = new SysUser();

        user.setId(id);
        user.setStudentNo(studentNo);
        user.setRealName(realName);
        user.setClassName("2025级1班");
        user.setPovertyStatus((short) 1);
        user.setPovertyLevel((short) 1);
        user.setStatus((short) 1);
        user.setDeleted((short) 0);

        return user;
    }

    private PovertyGrade grade(
            Long id,
            String studentNo,
            String realName,
            String className,
            String major,
            String study,
            String comprehensive
    ) {

        PovertyGrade grade = new PovertyGrade();

        grade.setId(id);
        grade.setStudentNo(studentNo);
        grade.setRealName(realName);
        grade.setClassName(className);
        grade.setMajor(major);
        grade.setSemester("2025-2026-1");
        grade.setStudyScore(new BigDecimal(study));
        grade.setComprehensiveScore(new BigDecimal(comprehensive));

        return grade;
    }

    private MockMultipartFile excel(String[] header, String[]... rows) {

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("sheet1");

            Row headerRow = sheet.createRow(0);

            for (int c = 0; c < header.length; c++) {
                headerRow.createCell(c).setCellValue(header[c]);
            }

            for (int r = 0; r < rows.length; r++) {

                Row row = sheet.createRow(r + 1);

                for (int c = 0; c < rows[r].length; c++) {
                    row.createCell(c).setCellValue(rows[r][c]);
                }
            }

            workbook.write(out);

            return new MockMultipartFile(
                    "file",
                    "poverty.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    out.toByteArray()
            );

        } catch (Exception e) {

            throw new IllegalStateException(e);
        }
    }

    /**
     * 从查询条件中取出字符串参数（模拟按学号 / 学期查询）
     */
    @SuppressWarnings("unchecked")
    private String firstNameOf(Object wrapper) {

        if (!(wrapper instanceof AbstractWrapper)) {
            return null;
        }

        AbstractWrapper<?, ?, ?> condition =
                (AbstractWrapper<?, ?, ?>) wrapper;

        try {
            condition.getSqlSegment();
        } catch (Exception ignored) {
            // 忽略
        }

        for (Object value : condition.getParamNameValuePairs().values()) {

            if (value instanceof String) {
                return (String) value;
            }
        }

        return null;
    }
}
