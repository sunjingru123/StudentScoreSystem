package com.student.studentscoresystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.student.studentscoresystem.entity.PovertyActivity;
import com.student.studentscoresystem.entity.PovertyGrade;
import com.student.studentscoresystem.entity.ScoreApply;
import com.student.studentscoresystem.entity.SysUser;
import com.student.studentscoresystem.mapper.PovertyActivityMapper;
import com.student.studentscoresystem.mapper.PovertyGradeMapper;
import com.student.studentscoresystem.mapper.ScoreApplyMapper;
import com.student.studentscoresystem.mapper.SysUserMapper;
import com.student.studentscoresystem.vo.PovertyActivityVO;
import com.student.studentscoresystem.vo.PovertyAwardVO;
import com.student.studentscoresystem.vo.PovertyGradeRankVO;
import com.student.studentscoresystem.vo.PovertyStudentVO;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * =========================================================
 * 贫困生管理（仅指定辅导员可见）
 * =========================================================
 *
 * 功能：
 *
 * 1. 导入困难学生名单（困难 / 特殊困难）；
 * 2. 导入贫困生参加活动情况；
 * 3. 查看贫困生获奖情况（来自个人证书申报）；
 * 4. 导入学习成绩 / 综测成绩，查看班级排名与专业排名。
 *
 * 约定：
 *
 * 1. 所有写操作校验权限，无权限抛出 SecurityException；
 * 2. 学号与姓名必须同时匹配系统学生，才认为同一人；
 * 3. 单行失败只记录原因，不影响其它行；
 * 4. 不修改任何既有加分、审核与统计逻辑。
 * =========================================================
 */
@Service
public class PovertyCenterService {

    /** 困难 */
    public static final short LEVEL_HARD = 1;

    /** 特殊困难 */
    public static final short LEVEL_SPECIAL = 2;

    public static final String LEVEL_NONE_TEXT = "普通学生";

    public static final String LEVEL_HARD_TEXT = "困难";

    public static final String LEVEL_SPECIAL_TEXT = "特殊困难";

    private static final String DEFAULT_SEMESTER = "未指定学期";

    private static final int MAX_ERRORS = 200;

    private static final Pattern DATE_PATTERN =
            Pattern.compile("(\\d{4})\\D{0,2}(\\d{1,2})\\D{0,2}(\\d{1,2})");

    /**
     * 排名写法：3 或 3/42
     */
    private static final Pattern RANK_PATTERN =
            Pattern.compile("(\\d+)\\s*[/／]\\s*(\\d+)");

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final SysUserMapper sysUserMapper;

    private final PovertyActivityMapper activityMapper;

    private final PovertyGradeMapper gradeMapper;

    private final ScoreApplyMapper scoreApplyMapper;

    private final PovertyCenterPermissionService permissionService;

    public PovertyCenterService(
            SysUserMapper sysUserMapper,
            PovertyActivityMapper activityMapper,
            PovertyGradeMapper gradeMapper,
            ScoreApplyMapper scoreApplyMapper,
            PovertyCenterPermissionService permissionService
    ) {

        this.sysUserMapper = sysUserMapper;
        this.activityMapper = activityMapper;
        this.gradeMapper = gradeMapper;
        this.scoreApplyMapper = scoreApplyMapper;
        this.permissionService = permissionService;
    }

    /* =========================================================
     * 模板下载
     * ========================================================= */

    public byte[] buildStudentTemplate(Long userId) {

        permissionService.requireManager(userId);

        return buildWorkbook(
                "困难学生名单",
                new String[]{
                        "序号", "姓名", "学号", "性别", "专业", "班级", "原认定等级"
                },
                new int[]{8, 14, 18, 8, 26, 16, 14},
                new String[]{
                        "1. 学号、姓名必须与系统一致，两者对不上的行会被拦截；",
                        "2.「原认定等级」填写：困难 / 特殊困难；",
                        "3. 专业、班级仅用于核对，不影响识别；",
                        "4. 默认是「覆盖」导入：以本次名单为准，原名单中本次未出现的学生会取消困难标记；",
                        "5. 只想新增/修正、不清空原名单时，在上传处选择「仅追加」。"
                }
        );
    }

    public byte[] buildActivityTemplate(Long userId) {

        permissionService.requireManager(userId);

        return buildWorkbook(
                "贫困生参加活动情况",
                new String[]{"学号", "姓名", "班级", "时间", "活动名称", "备注"},
                new int[]{18, 14, 16, 14, 32, 26},
                new String[]{
                        "1. 学号必须存在于系统中，姓名填写时必须与系统一致；",
                        "2. 时间支持 2026.10.22、2026-10-22、2026年10月22日 等写法；",
                        "3. 同一学生 + 同一活动 + 同一时间只允许导入一次；",
                        "4. 备注可不填。"
                }
        );
    }

    public byte[] buildGradeTemplate(Long userId) {

        permissionService.requireGradeManager(userId);

        return buildWorkbook(
                "学生成绩",
                new String[]{
                        "学号", "姓名", "班级", "专业", "学期",
                        "学习成绩", "学习-专业排名",
                        "综测成绩", "综测-专业排名"
                },
                new int[]{18, 14, 16, 26, 16, 12, 15, 12, 15},
                new String[]{
                        "1.「学习成绩 / 综测成绩」填写分数（可小数）；",
                        "2. 班级排名无需填写；专业排名可留空，未提供的排名按已导入成绩计算；",
                        "3. 排名可直接写名次（如 3），也可写「名次/总人数」（如 3/42）；",
                        "4. 若填写了排名，则优先使用导入的排名（以学院官方排名为准）；",
                        "5.「学期」不填时归入「未指定学期」；",
                        "6. 同一学号 + 同一学期重复导入会覆盖更新。"
                }
        );
    }

    /* =========================================================
     * 导入困难学生名单
     * ========================================================= */

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importStudents(
            Long userId,
            MultipartFile file,
            boolean replace
    ) {

        permissionService.requireManager(userId);

        List<Map<String, String>> rows = readRows(file);

        List<Map<String, Object>> errors = new ArrayList<>();

        Set<Long> importedIds = new HashSet<>();

        int success = 0;

        int hard = 0;

        int special = 0;

        for (Map<String, String> row : rows) {

            String studentNo = value(row, "no");
            String realName = value(row, "name");

            if (studentNo.isEmpty()) {

                addError(errors, row, "学号不能为空");
                continue;
            }

            SysUser student = findStudent(studentNo);

            if (student == null) {

                addError(errors, row, "系统中不存在该学号：" + studentNo);
                continue;
            }

            if (!realName.isEmpty()
                    && !realName.equals(student.getRealName())) {

                addError(
                        errors,
                        row,
                        "学号与姓名不一致：系统姓名是【"
                                + student.getRealName()
                                + "】"
                );
                continue;
            }

            short level = parseLevel(value(row, "level"));

            String major = value(row, "major");

            LambdaUpdateWrapper<SysUser> update =
                    new LambdaUpdateWrapper<SysUser>()
                            .eq(SysUser::getId, student.getId())
                            .set(SysUser::getPovertyStatus, (short) 1)
                            .set(SysUser::getPovertyLevel, level)
                            .set(SysUser::getUpdateTime, LocalDateTime.now());

            if (!major.isEmpty()) {
                update.set(SysUser::getMajor, major);
            }

            sysUserMapper.update(null, update);

            importedIds.add(student.getId());

            success++;

            if (level == LEVEL_SPECIAL) {
                special++;
            } else {
                hard++;
            }

            if (errors.size() >= MAX_ERRORS) {
                break;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        /*
         * 覆盖模式：
         * 以本次名单为准，原有但本次名单里没有（或学号姓名对不上）的学生
         * 会取消困难标记。一条都没导入成功时不做清零，避免误操作。
         */
        int cleared = 0;

        if (replace && success > 0) {

            cleared = clearStudentsNotInList(importedIds);
        }

        result.put("totalCount", rows.size());
        result.put("successCount", success);
        result.put("failCount", errors.size());
        result.put("hardCount", hard);
        result.put("specialCount", special);
        result.put("clearedCount", cleared);
        result.put("mode", replace ? "replace" : "append");
        result.put("errors", errors);
        result.put(
                "message",
                "困难学生名单导入完成：成功 " + success
                        + " 条（困难 " + hard + "，特殊困难 " + special
                        + "），失败 " + errors.size() + " 条"
                        + (replace
                        ? "，已取消名单外学生 " + cleared + " 人"
                        : "")
        );

        return result;
    }

    /**
     * 覆盖模式：取消不在本次名单中的困难学生标记
     */
    private int clearStudentsNotInList(Set<Long> importedIds) {

        List<SysUser> current = sysUserMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getPovertyStatus, (short) 1)
                        .eq(SysUser::getDeleted, (short) 0)
        );

        if (current == null || current.isEmpty()) {
            return 0;
        }

        int cleared = 0;

        for (SysUser user : current) {

            if (user.getId() == null || importedIds.contains(user.getId())) {
                continue;
            }

            sysUserMapper.update(
                    null,
                    new LambdaUpdateWrapper<SysUser>()
                            .eq(SysUser::getId, user.getId())
                            .set(SysUser::getPovertyStatus, (short) 0)
                            .set(SysUser::getPovertyLevel, (short) 0)
                            .set(SysUser::getUpdateTime, LocalDateTime.now())
            );

            cleared++;
        }

        return cleared;
    }

    /* =========================================================
     * 单个贫困生的修改 / 移除
     * ========================================================= */

    /**
     * 修改单个学生的困难级别
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updateStudentLevel(
            Long userId,
            Long studentId,
            Integer level
    ) {

        permissionService.requireManager(userId);

        if (studentId == null) {

            throw new IllegalArgumentException("缺少学生 ID");
        }

        if (level == null
                || (level != LEVEL_HARD && level != LEVEL_SPECIAL)) {

            throw new IllegalArgumentException(
                    "困难级别只能是困难或特殊困难"
            );
        }

        SysUser student = sysUserMapper.selectById(studentId);

        if (student == null) {

            throw new IllegalArgumentException("学生不存在");
        }

        sysUserMapper.update(
                null,
                new LambdaUpdateWrapper<SysUser>()
                        .eq(SysUser::getId, studentId)
                        .set(SysUser::getPovertyStatus, (short) 1)
                        .set(SysUser::getPovertyLevel, level.shortValue())
                        .set(SysUser::getUpdateTime, LocalDateTime.now())
        );

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("studentId", studentId);
        result.put("studentNo", student.getStudentNo());
        result.put("realName", student.getRealName());
        result.put("povertyLevel", level);
        result.put("povertyLevelText", levelText(level));
        result.put(
                "message",
                student.getRealName() + " 已设为「" + levelText(level) + "」"
        );

        return result;
    }

    /**
     * 从困难学生名单中移除单个学生
     *
     * 只取消困难标记，不删除历史活动与成绩记录。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> removeStudent(
            Long userId,
            Long studentId
    ) {

        permissionService.requireManager(userId);

        if (studentId == null) {

            throw new IllegalArgumentException("缺少学生 ID");
        }

        SysUser student = sysUserMapper.selectById(studentId);

        if (student == null) {

            throw new IllegalArgumentException("学生不存在");
        }

        if (!Short.valueOf((short) 1).equals(student.getPovertyStatus())) {

            throw new IllegalArgumentException("该学生不在困难学生名单中");
        }

        sysUserMapper.update(
                null,
                new LambdaUpdateWrapper<SysUser>()
                        .eq(SysUser::getId, studentId)
                        .set(SysUser::getPovertyStatus, (short) 0)
                        .set(SysUser::getPovertyLevel, (short) 0)
                        .set(SysUser::getUpdateTime, LocalDateTime.now())
        );

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("studentId", studentId);
        result.put("studentNo", student.getStudentNo());
        result.put("realName", student.getRealName());
        result.put(
                "message",
                student.getRealName() + " 已从困难学生名单中移除"
        );

        return result;
    }

    /* =========================================================
     * 导入贫困生参加活动情况
     * ========================================================= */

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importActivities(
            Long userId,
            MultipartFile file
    ) {

        permissionService.requireManager(userId);

        List<Map<String, String>> rows = readRows(file);

        List<Map<String, Object>> errors = new ArrayList<>();

        Set<String> seen = new HashSet<>();

        int success = 0;

        LocalDateTime now = LocalDateTime.now();

        for (Map<String, String> row : rows) {

            String studentNo = value(row, "no");
            String realName = value(row, "name");
            String activityName = value(row, "activity");

            if (studentNo.isEmpty()) {

                addError(errors, row, "学号不能为空");
                continue;
            }

            if (activityName.isEmpty()) {

                addError(errors, row, "活动名称不能为空");
                continue;
            }

            SysUser student = findStudent(studentNo);

            if (student == null) {

                addError(errors, row, "系统中不存在该学号：" + studentNo);
                continue;
            }

            if (!realName.isEmpty()
                    && !realName.equals(student.getRealName())) {

                addError(
                        errors,
                        row,
                        "学号与姓名不一致：系统姓名是【"
                                + student.getRealName()
                                + "】"
                );
                continue;
            }

            String dateText = value(row, "date");

            LocalDate activityDate = parseDate(dateText);

            if (!dateText.isEmpty() && activityDate == null) {

                addError(errors, row, "时间格式无法识别：" + dateText);
                continue;
            }

            String key = studentNo + "|" + activityName + "|"
                    + (activityDate == null ? "" : activityDate.toString());

            if (!seen.add(key + "@file")) {

                addError(errors, row, "本次导入文件中该活动记录重复出现");
                continue;
            }

            Long exists = activityMapper.selectCount(
                    new LambdaQueryWrapper<PovertyActivity>()
                            .eq(PovertyActivity::getStudentNo, studentNo)
                            .eq(PovertyActivity::getActivityName, activityName)
                            .eq(PovertyActivity::getActivityDate, activityDate)
            );

            if (exists != null && exists > 0) {

                addError(errors, row, "该活动记录已存在，请勿重复导入");
                continue;
            }

            PovertyActivity entity = new PovertyActivity();

            entity.setStudentId(student.getId());
            entity.setStudentNo(studentNo);
            entity.setRealName(student.getRealName());
            entity.setClassName(
                    value(row, "className").isEmpty()
                            ? student.getClassName()
                            : value(row, "className")
            );
            entity.setActivityName(activityName);
            entity.setActivityDate(activityDate);
            entity.setRemark(value(row, "remark"));
            entity.setImporterId(userId);
            entity.setCreateTime(now);

            if (activityMapper.insert(entity) > 0) {

                success++;

            } else {

                addError(errors, row, "活动记录保存失败");
            }

            if (errors.size() >= MAX_ERRORS) {
                break;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalCount", rows.size());
        result.put("successCount", success);
        result.put("failCount", errors.size());
        result.put("errors", errors);
        result.put(
                "message",
                "贫困生参加活动情况导入完成：成功 " + success
                        + " 条，失败 " + errors.size() + " 条"
        );

        return result;
    }

    /* =========================================================
     * 导入学习成绩 / 综测成绩
     * ========================================================= */

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importGrades(
            Long userId,
            MultipartFile file
    ) {

        permissionService.requireGradeManager(userId);

        List<Map<String, String>> rows = readRows(file);

        List<Map<String, Object>> errors = new ArrayList<>();

        int insertCount = 0;

        int updateCount = 0;

        LocalDateTime now = LocalDateTime.now();

        for (Map<String, String> row : rows) {

            String studentNo = value(row, "no");
            String realName = value(row, "name");

            if (studentNo.isEmpty()) {

                addError(errors, row, "学号不能为空");
                continue;
            }

            SysUser student = findStudent(studentNo);

            if (student == null) {

                addError(errors, row, "系统中不存在该学号：" + studentNo);
                continue;
            }

            if (!realName.isEmpty()
                    && !realName.equals(student.getRealName())) {

                addError(
                        errors,
                        row,
                        "学号与姓名不一致：系统姓名是【"
                                + student.getRealName()
                                + "】"
                );
                continue;
            }

            BigDecimal studyScore = parseScore(value(row, "studyScore"));
            BigDecimal comprehensiveScore =
                    parseScore(value(row, "comprehensiveScore"));

            /* 学院成绩表里自带的排名（可选） */
            String rankStudyClassText = value(row, "classRankStudy");
            String rankStudyMajorText = value(row, "majorRankStudy");
            String rankComprehensiveClassText =
                    value(row, "classRankComprehensive");
            String rankComprehensiveMajorText =
                    value(row, "majorRankComprehensive");

            if (studyScore == null && comprehensiveScore == null) {

                addError(errors, row, "学习成绩和综测成绩至少填写一项");
                continue;
            }

            String scoreError = checkScore(studyScore, comprehensiveScore);

            if (scoreError != null) {

                addError(errors, row, scoreError);
                continue;
            }

            String semester = value(row, "semester");

            if (semester.isEmpty()) {
                semester = DEFAULT_SEMESTER;
            }

            String className = value(row, "className").isEmpty()
                    ? student.getClassName()
                    : value(row, "className");

            String major = value(row, "major").isEmpty()
                    ? student.getMajor()
                    : value(row, "major");

            PovertyGrade exist = gradeMapper.selectOne(
                    new LambdaQueryWrapper<PovertyGrade>()
                            .eq(PovertyGrade::getStudentNo, studentNo)
                            .eq(PovertyGrade::getSemester, semester)
                            .last("LIMIT 1")
            );

            if (exist == null) {

                PovertyGrade entity = new PovertyGrade();

                entity.setStudentId(student.getId());
                entity.setStudentNo(studentNo);
                entity.setRealName(student.getRealName());
                entity.setClassName(className);
                entity.setMajor(major);
                entity.setSemester(semester);
                entity.setStudyScore(studyScore);
                entity.setComprehensiveScore(comprehensiveScore);
                entity.setClassRankStudy(parseRank(rankStudyClassText));
                entity.setClassSizeStudy(parseRankSize(rankStudyClassText));
                entity.setMajorRankStudy(parseRank(rankStudyMajorText));
                entity.setMajorSizeStudy(parseRankSize(rankStudyMajorText));
                entity.setClassRankComprehensive(
                        parseRank(rankComprehensiveClassText)
                );
                entity.setClassSizeComprehensive(
                        parseRankSize(rankComprehensiveClassText)
                );
                entity.setMajorRankComprehensive(
                        parseRank(rankComprehensiveMajorText)
                );
                entity.setMajorSizeComprehensive(
                        parseRankSize(rankComprehensiveMajorText)
                );
                entity.setImporterId(userId);
                entity.setCreateTime(now);

                if (gradeMapper.insert(entity) > 0) {
                    insertCount++;
                } else {
                    addError(errors, row, "成绩保存失败");
                }

            } else {

                exist.setRealName(student.getRealName());
                exist.setClassName(className);
                exist.setMajor(major);
                exist.setStudyScore(studyScore);
                exist.setComprehensiveScore(comprehensiveScore);
                exist.setClassRankStudy(parseRank(rankStudyClassText));
                exist.setClassSizeStudy(parseRankSize(rankStudyClassText));
                exist.setMajorRankStudy(parseRank(rankStudyMajorText));
                exist.setMajorSizeStudy(parseRankSize(rankStudyMajorText));
                exist.setClassRankComprehensive(
                        parseRank(rankComprehensiveClassText)
                );
                exist.setClassSizeComprehensive(
                        parseRankSize(rankComprehensiveClassText)
                );
                exist.setMajorRankComprehensive(
                        parseRank(rankComprehensiveMajorText)
                );
                exist.setMajorSizeComprehensive(
                        parseRankSize(rankComprehensiveMajorText)
                );
                exist.setImporterId(userId);

                if (gradeMapper.updateById(exist) > 0) {
                    updateCount++;
                } else {
                    addError(errors, row, "成绩更新失败");
                }
            }

            if (errors.size() >= MAX_ERRORS) {
                break;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalCount", rows.size());
        result.put("successCount", insertCount + updateCount);
        result.put("insertCount", insertCount);
        result.put("updateCount", updateCount);
        result.put("failCount", errors.size());
        result.put("errors", errors);
        result.put(
                "message",
                "成绩导入完成：新增 " + insertCount
                        + " 条，更新 " + updateCount
                        + " 条，失败 " + errors.size() + " 条"
        );

        return result;
    }

    /* =========================================================
     * 查询
     * ========================================================= */

    public List<PovertyStudentVO> listStudents(
            Long userId,
            String keyword,
            Integer level
    ) {

        permissionService.requireManager(userId);

        LambdaQueryWrapper<SysUser> wrapper =
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getPovertyStatus, (short) 1)
                        .eq(SysUser::getDeleted, (short) 0);

        if (level != null && level > 0) {

            wrapper.eq(SysUser::getPovertyLevel, level.shortValue());
        }

        String kw = keyword == null ? "" : keyword.trim();

        if (!kw.isEmpty()) {

            wrapper.and(w -> w
                    .like(SysUser::getRealName, kw)
                    .or()
                    .like(SysUser::getStudentNo, kw)
                    .or()
                    .like(SysUser::getClassName, kw)
            );
        }

        wrapper.orderByAsc(SysUser::getClassName)
                .orderByAsc(SysUser::getStudentNo);

        List<SysUser> users = sysUserMapper.selectList(wrapper);

        List<PovertyStudentVO> list = new ArrayList<>();

        if (users == null) {
            return list;
        }

        for (SysUser user : users) {

            PovertyStudentVO vo = new PovertyStudentVO();

            vo.setStudentId(user.getId());
            vo.setStudentNo(user.getStudentNo());
            vo.setRealName(user.getRealName());
            vo.setClassName(user.getClassName());
            vo.setMajor(user.getMajor());
            vo.setPovertyLevel(levelOf(user));
            vo.setPovertyLevelText(levelText(levelOf(user)));

            list.add(vo);
        }

        return list;
    }

    public List<PovertyActivityVO> listActivities(
            Long userId,
            String keyword
    ) {

        return listActivities(userId, keyword, null);
    }

    public List<PovertyActivityVO> listActivities(
            Long userId,
            String keyword,
            String activityName
    ) {

        permissionService.requireManager(userId);

        LambdaQueryWrapper<PovertyActivity> wrapper =
                new LambdaQueryWrapper<PovertyActivity>();

        String activity = activityName == null ? "" : activityName.trim();

        if (!activity.isEmpty()) {

            wrapper.eq(PovertyActivity::getActivityName, activity);
        }

        String kw = keyword == null ? "" : keyword.trim();

        if (!kw.isEmpty()) {

            wrapper.and(w -> w
                    .like(PovertyActivity::getRealName, kw)
                    .or()
                    .like(PovertyActivity::getStudentNo, kw)
                    .or()
                    .like(PovertyActivity::getActivityName, kw)
            );
        }

        wrapper.orderByDesc(PovertyActivity::getActivityDate)
                .orderByDesc(PovertyActivity::getId);

        List<PovertyActivity> rows = activityMapper.selectList(wrapper);

        List<PovertyActivityVO> list = new ArrayList<>();

        if (rows == null) {
            return list;
        }

        Map<String, SysUser> students = new HashMap<>();

        for (PovertyActivity row : rows) {

            if (row.getStudentNo() != null
                    && !students.containsKey(row.getStudentNo())) {

                students.put(row.getStudentNo(), findStudent(row.getStudentNo()));
            }
        }

        for (PovertyActivity row : rows) {

            PovertyActivityVO vo = new PovertyActivityVO();

            vo.setId(row.getId());
            vo.setStudentId(row.getStudentId());
            vo.setStudentNo(row.getStudentNo());
            vo.setRealName(row.getRealName());
            vo.setClassName(row.getClassName());
            vo.setActivityName(row.getActivityName());
            vo.setActivityDate(row.getActivityDate());
            vo.setRemark(row.getRemark());

            vo.setPovertyLevelText(
                    levelText(levelOf(students.get(row.getStudentNo())))
            );

            list.add(vo);
        }

        return list;
    }

    /**
     * 已导入的活动名称列表（去重、倒序）
     */
    public List<String> listActivityNames(Long userId) {

        permissionService.requireManager(userId);

        List<PovertyActivity> rows = activityMapper.selectList(
                new LambdaQueryWrapper<PovertyActivity>()
                        .select(PovertyActivity::getActivityName)
                        .groupBy(PovertyActivity::getActivityName)
        );

        List<String> names = new ArrayList<>();

        if (rows == null) {
            return names;
        }

        for (PovertyActivity row : rows) {

            if (row.getActivityName() != null
                    && !row.getActivityName().isBlank()) {

                names.add(row.getActivityName());
            }
        }

        names.sort(Comparator.reverseOrder());

        return names;
    }

    /**
     * 追加活动导入模板：学号 / 姓名 / 班级
     */
    public byte[] buildActivityAppendTemplate(Long userId) {

        permissionService.requireManager(userId);

        return buildWorkbook(
                "活动参与学生",
                new String[]{"学号", "姓名", "班级"},
                new int[]{18, 14, 16},
                new String[]{
                        "1. 先在页面填写或选择活动名称、活动时间，再上传本表；",
                        "2. 表内只填写该活动的参与学生：学号、姓名、班级；",
                        "3. 学号必须存在于系统中，姓名填写时必须与系统一致；",
                        "4. 同一学生同一活动同一时间重复导入会被拦截。"
                }
        );
    }

    /**
     * 追加一场活动的参与学生（不影响已有记录）
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> appendActivity(
            Long userId,
            String activityName,
            String activityDate,
            MultipartFile file
    ) {

        permissionService.requireManager(userId);

        String name = activityName == null ? "" : activityName.trim();

        if (name.isEmpty()) {

            throw new IllegalArgumentException("请填写活动名称");
        }

        if (name.length() > 200) {

            throw new IllegalArgumentException("活动名称不能超过 200 个字符");
        }

        LocalDate date = parseDate(activityDate);

        if (activityDate != null
                && !activityDate.isBlank()
                && date == null) {

            throw new IllegalArgumentException(
                    "活动时间格式无法识别：" + activityDate
            );
        }

        List<Map<String, String>> rows = readRows(file);

        List<Map<String, Object>> errors = new ArrayList<>();

        Set<String> seen = new HashSet<>();

        int success = 0;

        LocalDateTime now = LocalDateTime.now();

        for (Map<String, String> row : rows) {

            String studentNo = value(row, "no");
            String realName = value(row, "name");

            if (studentNo.isEmpty()) {

                addError(errors, row, "学号不能为空");
                continue;
            }

            SysUser student = findStudent(studentNo);

            if (student == null) {

                addError(errors, row, "系统中不存在该学号：" + studentNo);
                continue;
            }

            if (!realName.isEmpty()
                    && !realName.equals(student.getRealName())) {

                addError(
                        errors,
                        row,
                        "学号与姓名不一致：系统姓名是【"
                                + student.getRealName()
                                + "】"
                );
                continue;
            }

            String key = studentNo + "|" + name + "|"
                    + (date == null ? "" : date.toString());

            if (!seen.add(key)) {

                addError(errors, row, "本次导入文件中该学生重复出现");
                continue;
            }

            Long exists = activityMapper.selectCount(
                    new LambdaQueryWrapper<PovertyActivity>()
                            .eq(PovertyActivity::getStudentNo, studentNo)
                            .eq(PovertyActivity::getActivityName, name)
                            .eq(PovertyActivity::getActivityDate, date)
            );

            if (exists != null && exists > 0) {

                addError(errors, row, "该学生在此活动下的记录已存在");
                continue;
            }

            PovertyActivity entity = new PovertyActivity();

            entity.setStudentId(student.getId());
            entity.setStudentNo(studentNo);
            entity.setRealName(student.getRealName());
            entity.setClassName(
                    value(row, "className").isEmpty()
                            ? student.getClassName()
                            : value(row, "className")
            );
            entity.setActivityName(name);
            entity.setActivityDate(date);
            entity.setImporterId(userId);
            entity.setCreateTime(now);

            if (activityMapper.insert(entity) > 0) {

                success++;

            } else {

                addError(errors, row, "活动记录保存失败");
            }

            if (errors.size() >= MAX_ERRORS) {
                break;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("activityName", name);
        result.put("totalCount", rows.size());
        result.put("successCount", success);
        result.put("failCount", errors.size());
        result.put("errors", errors);
        result.put(
                "message",
                "追加活动完成：成功 " + success
                        + " 条，失败 " + errors.size() + " 条"
        );

        return result;
    }

    /**
     * 删除单条活动参与记录
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> deleteActivity(Long userId, Long id) {

        permissionService.requireManager(userId);

        if (id == null) {

            throw new IllegalArgumentException("缺少记录 ID");
        }

        PovertyActivity record = activityMapper.selectById(id);

        if (record == null) {

            throw new IllegalArgumentException("活动记录不存在");
        }

        activityMapper.deleteById(id);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("id", id);
        result.put(
                "message",
                (record.getRealName() == null
                        ? "该学生"
                        : record.getRealName())
                        + " 在「" + record.getActivityName()
                        + "」中的参与记录已删除"
        );

        return result;
    }

    public List<PovertyAwardVO> listAwards(
            Long userId,
            String keyword
    ) {

        return listAwards(userId, keyword, "AWARD");
    }

    /**
     * 贫困生申报记录（按板块）
     *
     * @param projectType AWARD = 获奖，RESEARCH = 科研，INNOVATION = 大创
     */
    public List<PovertyAwardVO> listAwards(
            Long userId,
            String keyword,
            String projectType
    ) {

        permissionService.requireManager(userId);

        String targetType = projectType == null || projectType.isBlank()
                ? "AWARD"
                : projectType.trim().toUpperCase();

        List<SysUser> povertyStudents =
                sysUserMapper.selectList(
                        new LambdaQueryWrapper<SysUser>()
                                .eq(SysUser::getPovertyStatus, (short) 1)
                                .eq(SysUser::getDeleted, (short) 0)
                );

        List<PovertyAwardVO> list = new ArrayList<>();

        if (povertyStudents == null || povertyStudents.isEmpty()) {

            return list;
        }

        Map<Long, SysUser> byId = new LinkedHashMap<>();

        List<Long> ids = new ArrayList<>();

        for (SysUser student : povertyStudents) {

            if (student.getId() == null) {
                continue;
            }

            byId.put(student.getId(), student);
            ids.add(student.getId());
        }

        if (ids.isEmpty()) {
            return list;
        }

        List<ScoreApply> applies = scoreApplyMapper.selectList(
                new LambdaQueryWrapper<ScoreApply>()
                        .in(ScoreApply::getStudentId, ids)
                        .eq(ScoreApply::getApplyType, "CERTIFICATE")
                        .eq(ScoreApply::getProjectType, targetType)
                        .orderByDesc(ScoreApply::getCreateTime)
        );

        if (applies == null) {
            return list;
        }

        String kw = keyword == null ? "" : keyword.trim();

        for (ScoreApply apply : applies) {

            SysUser student = byId.get(apply.getStudentId());

            if (student == null) {
                continue;
            }

            JsonNode detail = parseJson(apply.getDescription());

            PovertyAwardVO vo = new PovertyAwardVO();

            vo.setApplyId(apply.getId());
            vo.setStudentId(student.getId());
            vo.setStudentNo(student.getStudentNo());
            vo.setRealName(student.getRealName());
            vo.setClassName(student.getClassName());
            vo.setPovertyLevelText(levelText(levelOf(student)));

            vo.setAwardName(text(detail, "awardName"));
            vo.setAwardLevel(text(detail, "awardLevel"));
            vo.setAwardGrade(text(detail, "awardGrade"));
            vo.setAwardTime(text(detail, "awardTime"));
            vo.setAwardCategory(text(detail, "awardCategory"));

            int status = apply.getStatus() == null ? 0 : apply.getStatus();
            vo.setStatus(status);
            vo.setStatusText(statusText(status));
            vo.setScore(apply.getApplyScore());

            if (!kw.isEmpty()
                    && !contains(vo.getRealName(), kw)
                    && !contains(vo.getStudentNo(), kw)
                    && !contains(vo.getAwardName(), kw)) {

                continue;
            }

            list.add(vo);
        }

        return list;
    }

    /**
     * 成绩与排名
     *
     * @param semester 不传时取最近一次导入的学期
     */
    public List<PovertyGradeRankVO> listGrades(
            Long userId,
            String semester,
            String keyword
    ) {

        permissionService.requireGradeManager(userId);

        String target = semester == null ? "" : semester.trim();

        if (target.isEmpty()) {
            target = latestSemester();
        }

        if (target.isEmpty()) {
            return new ArrayList<>();
        }

        List<PovertyGrade> rows = gradeMapper.selectList(
                new LambdaQueryWrapper<PovertyGrade>()
                        .eq(PovertyGrade::getSemester, target)
        );

        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }

        Map<Long, Integer> classRankStudy = new HashMap<>();
        Map<Long, Integer> classRankComprehensive = new HashMap<>();
        Map<Long, Integer> majorRankStudy = new HashMap<>();
        Map<Long, Integer> majorRankComprehensive = new HashMap<>();

        Map<Long, Integer> classSizeStudy = new HashMap<>();
        Map<Long, Integer> classSizeComprehensive = new HashMap<>();
        Map<Long, Integer> majorSizeStudy = new HashMap<>();
        Map<Long, Integer> majorSizeComprehensive = new HashMap<>();

        rankByGroup(
                rows,
                PovertyGrade::getClassName,
                PovertyGrade::getStudyScore,
                classRankStudy,
                classSizeStudy
        );

        rankByGroup(
                rows,
                PovertyGrade::getClassName,
                PovertyGrade::getComprehensiveScore,
                classRankComprehensive,
                classSizeComprehensive
        );

        rankByGroup(
                rows,
                PovertyGrade::getMajor,
                PovertyGrade::getStudyScore,
                majorRankStudy,
                majorSizeStudy
        );

        rankByGroup(
                rows,
                PovertyGrade::getMajor,
                PovertyGrade::getComprehensiveScore,
                majorRankComprehensive,
                majorSizeComprehensive
        );

        Set<String> povertyNos = new HashSet<>();

        Map<String, SysUser> povertyByNo = new HashMap<>();

        List<SysUser> povertyStudents =
                sysUserMapper.selectList(
                        new LambdaQueryWrapper<SysUser>()
                                .eq(SysUser::getPovertyStatus, (short) 1)
                                .eq(SysUser::getDeleted, (short) 0)
                );

        if (povertyStudents != null) {

            for (SysUser user : povertyStudents) {

                if (user.getStudentNo() != null) {

                    povertyNos.add(user.getStudentNo());
                    povertyByNo.put(user.getStudentNo(), user);
                }
            }
        }

        String kw = keyword == null ? "" : keyword.trim();

        List<PovertyGradeRankVO> list = new ArrayList<>();

        for (PovertyGrade row : rows) {

            if (!povertyNos.contains(row.getStudentNo())) {
                continue;
            }

            if (!kw.isEmpty()
                    && !contains(row.getRealName(), kw)
                    && !contains(row.getStudentNo(), kw)
                    && !contains(row.getClassName(), kw)) {

                continue;
            }

            PovertyGradeRankVO vo = new PovertyGradeRankVO();

            vo.setStudentId(row.getStudentId());
            vo.setStudentNo(row.getStudentNo());
            vo.setRealName(row.getRealName());
            vo.setClassName(row.getClassName());
            vo.setMajor(row.getMajor());
            vo.setSemester(row.getSemester());
            vo.setStudyScore(row.getStudyScore());
            vo.setComprehensiveScore(row.getComprehensiveScore());

            /* 导入时自带的排名优先，未填写才用系统计算的排名 */
            vo.setClassRankStudy(
                    firstNonNull(
                            row.getClassRankStudy(),
                            classRankStudy.get(row.getId())
                    )
            );
            vo.setClassSizeStudy(
                    firstNonNull(
                            row.getClassSizeStudy(),
                            classSizeStudy.get(row.getId())
                    )
            );
            vo.setClassRankComprehensive(
                    firstNonNull(
                            row.getClassRankComprehensive(),
                            classRankComprehensive.get(row.getId())
                    )
            );
            vo.setClassSizeComprehensive(
                    firstNonNull(
                            row.getClassSizeComprehensive(),
                            classSizeComprehensive.get(row.getId())
                    )
            );
            vo.setMajorRankStudy(
                    firstNonNull(
                            row.getMajorRankStudy(),
                            majorRankStudy.get(row.getId())
                    )
            );
            vo.setMajorSizeStudy(
                    firstNonNull(
                            row.getMajorSizeStudy(),
                            majorSizeStudy.get(row.getId())
                    )
            );
            vo.setMajorRankComprehensive(
                    firstNonNull(
                            row.getMajorRankComprehensive(),
                            majorRankComprehensive.get(row.getId())
                    )
            );
            vo.setMajorSizeComprehensive(
                    firstNonNull(
                            row.getMajorSizeComprehensive(),
                            majorSizeComprehensive.get(row.getId())
                    )
            );

            vo.setPovertyLevelText(
                    levelText(levelOf(povertyByNo.get(row.getStudentNo())))
            );

            list.add(vo);
        }

        list.sort((a, b) -> {

            Integer left = a.getClassRankStudy();
            Integer right = b.getClassRankStudy();

            if (left == null && right == null) {
                return 0;
            }

            if (left == null) {
                return 1;
            }

            if (right == null) {
                return -1;
            }

            return Integer.compare(left, right);
        });

        return list;
    }

    /**
     * 删除整个学期的成绩与排名（仅管理员）
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> deleteGradesBySemester(
            Long userId,
            String semester
    ) {

        permissionService.requireGradeDeleter(userId);

        String target = semester == null ? "" : semester.trim();

        if (target.isEmpty()) {

            throw new IllegalArgumentException("请选择要删除的学期");
        }

        Long exists = gradeMapper.selectCount(
                new LambdaQueryWrapper<PovertyGrade>()
                        .eq(PovertyGrade::getSemester, target)
        );

        int deleted = 0;

        if (exists != null && exists > 0) {

            deleted = gradeMapper.delete(
                    new LambdaQueryWrapper<PovertyGrade>()
                            .eq(PovertyGrade::getSemester, target)
            );
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("semester", target);
        result.put("deletedCount", deleted);
        result.put(
                "message",
                "已删除「" + target + "」的成绩记录 " + deleted + " 条"
        );

        return result;
    }

    /**
     * 已导入成绩的学期列表（倒序）
     */
    public List<String> listSemesters(Long userId) {

        permissionService.requireGradeManager(userId);

        List<PovertyGrade> rows = gradeMapper.selectList(
                new LambdaQueryWrapper<PovertyGrade>()
                        .select(PovertyGrade::getSemester)
                        .groupBy(PovertyGrade::getSemester)
        );

        List<String> list = new ArrayList<>();

        if (rows == null) {
            return list;
        }

        for (PovertyGrade row : rows) {

            if (row.getSemester() != null && !row.getSemester().isBlank()) {
                list.add(row.getSemester());
            }
        }

        list.sort(Comparator.reverseOrder());

        return list;
    }

    /* =========================================================
     * 排名计算
     * ========================================================= */

    private void rankByGroup(
            List<PovertyGrade> rows,
            Function<PovertyGrade, String> groupBy,
            Function<PovertyGrade, BigDecimal> scoreOf,
            Map<Long, Integer> ranks,
            Map<Long, Integer> sizes
    ) {

        Map<String, List<PovertyGrade>> groups = new HashMap<>();

        for (PovertyGrade row : rows) {

            String key = groupBy.apply(row);

            if (key == null || key.isBlank() || scoreOf.apply(row) == null) {
                continue;
            }

            groups.computeIfAbsent(key.trim(), k -> new ArrayList<>())
                    .add(row);
        }

        for (List<PovertyGrade> group : groups.values()) {

            group.sort(
                    (a, b) -> scoreOf.apply(b).compareTo(scoreOf.apply(a))
            );

            BigDecimal previous = null;

            int rank = 0;

            for (int i = 0; i < group.size(); i++) {

                PovertyGrade row = group.get(i);

                BigDecimal current = scoreOf.apply(row);

                if (previous == null || current.compareTo(previous) != 0) {

                    rank = i + 1;
                    previous = current;
                }

                ranks.put(row.getId(), rank);
                sizes.put(row.getId(), group.size());
            }
        }
    }

    /* =========================================================
     * Excel
     * ========================================================= */

    private byte[] buildWorkbook(
            String sheetName,
            String[] headers,
            int[] widths,
            String[] notes
    ) {

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            XSSFSheet sheet = workbook.createSheet(sheetName);

            CellStyle headerStyle = workbook.createCellStyle();

            Font headerFont = workbook.createFont();

            headerFont.setBold(true);

            headerStyle.setFont(headerFont);

            Row header = sheet.createRow(0);

            for (int i = 0; i < headers.length; i++) {

                Cell cell = header.createCell(i);

                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);

                sheet.setColumnWidth(i, widths[i] * 256);
            }

            sheet.createFreezePane(0, 1);

            Sheet noteSheet = workbook.createSheet("填写说明");

            for (int i = 0; i < notes.length; i++) {

                noteSheet.createRow(i)
                        .createCell(0)
                        .setCellValue(notes[i]);
            }

            noteSheet.setColumnWidth(0, 90 * 256);

            workbook.write(out);

            return out.toByteArray();

        } catch (Exception e) {

            throw new IllegalStateException(
                    "生成导入模板失败：" + e.getMessage(),
                    e
            );
        }
    }

    /**
     * 读取 Excel，按表头文本定位列，不依赖列顺序
     */
    private List<Map<String, String>> readRows(MultipartFile file) {

        if (file == null || file.isEmpty()) {

            throw new IllegalArgumentException("请选择要导入的 Excel 文件");
        }

        String filename = file.getOriginalFilename();

        String lower = filename == null
                ? ""
                : filename.toLowerCase(Locale.ROOT);

        if (!lower.endsWith(".xlsx") && !lower.endsWith(".xls")) {

            throw new IllegalArgumentException(
                    "只支持 .xlsx 或 .xls 格式的 Excel 文件"
            );
        }

        try (InputStream in = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(in)) {

            if (workbook.getNumberOfSheets() == 0) {

                throw new IllegalArgumentException("Excel 中没有工作表");
            }

            Sheet sheet = workbook.getSheetAt(0);

            int headerIndex = findHeaderRow(sheet);

            if (headerIndex < 0) {

                throw new IllegalArgumentException(
                        "未找到表头（学号 / 姓名），请使用系统提供的导入模板"
                );
            }

            Map<String, Integer> columns =
                    mapColumns(sheet.getRow(headerIndex));

            if (!columns.containsKey("no")) {

                throw new IllegalArgumentException("模板缺少「学号」列");
            }

            DataFormatter formatter = new DataFormatter();

            List<Map<String, String>> rows = new ArrayList<>();

            for (int r = headerIndex + 1; r <= sheet.getLastRowNum(); r++) {

                Row row = sheet.getRow(r);

                if (row == null) {
                    continue;
                }

                Map<String, String> values = new HashMap<>();

                boolean empty = true;

                for (Map.Entry<String, Integer> entry : columns.entrySet()) {

                    String text = formatter.formatCellValue(
                            row.getCell(entry.getValue())
                    ).trim();

                    values.put(entry.getKey(), text);

                    if (!text.isEmpty()) {
                        empty = false;
                    }
                }

                if (empty) {
                    continue;
                }

                values.put("__row", String.valueOf(r + 1));

                rows.add(values);
            }

            return rows;

        } catch (IllegalArgumentException e) {

            throw e;

        } catch (Exception e) {

            throw new IllegalArgumentException(
                    "Excel 读取失败：" + e.getMessage()
            );
        }
    }

    private int findHeaderRow(Sheet sheet) {

        for (int r = 0; r <= sheet.getLastRowNum(); r++) {

            Row row = sheet.getRow(r);

            if (row == null) {
                continue;
            }

            DataFormatter formatter = new DataFormatter();

            int last = Math.max(row.getLastCellNum(), (short) 0);

            for (int c = 0; c < last; c++) {

                String text = formatter.formatCellValue(row.getCell(c)).trim();

                if ("学号".equals(text) || "姓名".equals(text)) {
                    return r;
                }
            }
        }

        return -1;
    }

    private Map<String, Integer> mapColumns(Row header) {

        Map<String, Integer> columns = new HashMap<>();

        if (header == null) {
            return columns;
        }

        DataFormatter formatter = new DataFormatter();

        int last = Math.max(header.getLastCellNum(), (short) 0);

        for (int c = 0; c < last; c++) {

            String key = columnKey(
                    formatter.formatCellValue(header.getCell(c))
            );

            if (key != null && !columns.containsKey(key)) {
                columns.put(key, c);
            }
        }

        return columns;
    }

    private String columnKey(String header) {

        if (header == null) {
            return null;
        }

        String value = header.trim();

        if (value.isEmpty()) {
            return null;
        }

        if ("学号".equals(value)) {
            return "no";
        }

        if ("姓名".equals(value)) {
            return "name";
        }

        if ("班级".equals(value)) {
            return "className";
        }

        if ("专业".equals(value)) {
            return "major";
        }

        if ("性别".equals(value)) {
            return "gender";
        }

        if (value.contains("排名")) {
            return rankKey(value);
        }

        if (value.contains("等级")) {
            return "level";
        }

        if (value.contains("学期")) {
            return "semester";
        }

        if (value.contains("学习成绩")) {
            return "studyScore";
        }

        if (value.contains("综测") || value.contains("综合测评")) {
            return "comprehensiveScore";
        }

        if (value.contains("活动名称") || "活动".equals(value)) {
            return "activity";
        }

        if ("时间".equals(value)
                || value.contains("活动时间")
                || value.contains("日期")) {

            return "date";
        }

        if ("备注".equals(value)) {
            return "remark";
        }

        return null;
    }

    /**
     * 排名列：区分 班级 / 专业 与 学习 / 综测
     */
    private String rankKey(String header) {

        boolean comprehensive = header.contains("综测")
                || header.contains("综合测评")
                || header.contains("综合素质");

        if (header.contains("班级") || header.contains("班排")) {

            return comprehensive
                    ? "classRankComprehensive"
                    : "classRankStudy";
        }

        if (header.contains("专业")) {

            return comprehensive
                    ? "majorRankComprehensive"
                    : "majorRankStudy";
        }

        /* 未注明范围的排名，按班级排名处理 */
        return comprehensive
                ? "classRankComprehensive"
                : "classRankStudy";
    }

    /* =========================================================
     * 工具
     * ========================================================= */

    private SysUser findStudent(String studentNo) {

        if (studentNo == null || studentNo.isBlank()) {
            return null;
        }

        return sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getStudentNo, studentNo.trim())
                        .eq(SysUser::getDeleted, (short) 0)
                        .last("LIMIT 1")
        );
    }

    private String latestSemester() {

        List<PovertyGrade> rows = gradeMapper.selectList(
                new LambdaQueryWrapper<PovertyGrade>()
                        .select(PovertyGrade::getSemester)
                        .groupBy(PovertyGrade::getSemester)
        );

        if (rows == null) {
            return "";
        }

        String latest = "";

        for (PovertyGrade row : rows) {

            if (row.getSemester() == null) {
                continue;
            }

            if (row.getSemester().compareTo(latest) > 0) {
                latest = row.getSemester();
            }
        }

        return latest;
    }

    private short parseLevel(String text) {

        if (text == null || text.isBlank()) {
            return LEVEL_HARD;
        }

        String value = text.trim();

        if (value.contains("特殊")) {
            return LEVEL_SPECIAL;
        }

        if (value.contains("普通") || value.contains("非贫困")) {
            return 0;
        }

        return LEVEL_HARD;
    }

    private int levelOf(SysUser user) {

        if (user == null) {
            return 0;
        }

        if (user.getPovertyLevel() != null && user.getPovertyLevel() > 0) {
            return user.getPovertyLevel();
        }

        return user.getPovertyStatus() != null && user.getPovertyStatus() == 1
                ? LEVEL_HARD
                : 0;
    }

    private String levelText(int level) {

        switch (level) {

            case LEVEL_SPECIAL:
                return LEVEL_SPECIAL_TEXT;

            case LEVEL_HARD:
                return LEVEL_HARD_TEXT;

            default:
                return LEVEL_NONE_TEXT;
        }
    }

    private String statusText(int status) {

        switch (status) {

            case 1:
                return "审核通过";

            case 2:
                return "审核驳回";

            default:
                return "待审核";
        }
    }

    private BigDecimal parseScore(String text) {

        if (text == null || text.isBlank()) {
            return null;
        }

        try {

            return new BigDecimal(text.trim().replace("+", ""));

        } catch (Exception e) {

            return null;
        }
    }

    /**
     * 解析排名：3 或 3/42
     */
    private Integer parseRank(String text) {

        if (text == null || text.isBlank()) {
            return null;
        }

        String value = text.trim();

        Matcher matcher = RANK_PATTERN.matcher(value);

        if (matcher.find()) {

            try {

                return Integer.valueOf(matcher.group(1));

            } catch (Exception e) {

                return null;
            }
        }

        try {

            return Integer.valueOf(value);

        } catch (Exception e) {

            return null;
        }
    }

    /**
     * 解析排名里的总人数（仅 3/42 这种写法有值）
     */
    private Integer parseRankSize(String text) {

        if (text == null || text.isBlank()) {
            return null;
        }

        Matcher matcher = RANK_PATTERN.matcher(text.trim());

        if (!matcher.find()) {
            return null;
        }

        try {

            return Integer.valueOf(matcher.group(2));

        } catch (Exception e) {

            return null;
        }
    }

    private Integer firstNonNull(Integer value, Integer fallback) {

        return value != null ? value : fallback;
    }

    private String checkScore(
            BigDecimal studyScore,
            BigDecimal comprehensiveScore
    ) {

        String error = checkOne(studyScore, "学习成绩");

        return error != null
                ? error
                : checkOne(comprehensiveScore, "综测成绩");
    }

    private String checkOne(BigDecimal score, String label) {

        if (score == null) {
            return null;
        }

        if (score.compareTo(BigDecimal.ZERO) < 0) {
            return label + "不能为负数";
        }

        if (score.compareTo(new BigDecimal("1000")) > 0) {
            return label + "超出合理范围（0-1000）";
        }

        return null;
    }

    private LocalDate parseDate(String text) {

        if (text == null || text.isBlank()) {
            return null;
        }

        Matcher matcher = DATE_PATTERN.matcher(text.trim());

        if (!matcher.find()) {
            return null;
        }

        try {

            return LocalDate.of(
                    Integer.parseInt(matcher.group(1)),
                    Integer.parseInt(matcher.group(2)),
                    Integer.parseInt(matcher.group(3))
            );

        } catch (Exception e) {

            return null;
        }
    }

    private JsonNode parseJson(String json) {

        if (json == null || json.isBlank()) {
            return null;
        }

        try {

            return OBJECT_MAPPER.readTree(json);

        } catch (Exception e) {

            return null;
        }
    }

    private String text(JsonNode node, String field) {

        if (node == null) {
            return "";
        }

        JsonNode value = node.get(field);

        return value == null || value.isNull() ? "" : value.asText("").trim();
    }

    private boolean contains(String source, String keyword) {

        return source != null && source.contains(keyword);
    }

    private String value(Map<String, String> row, String key) {

        String text = row.get(key);

        return text == null ? "" : text.trim();
    }

    private void addError(
            List<Map<String, Object>> errors,
            Map<String, String> row,
            String message
    ) {

        if (errors.size() >= MAX_ERRORS) {
            return;
        }

        Map<String, Object> error = new LinkedHashMap<>();

        error.put("row", row.get("__row"));
        error.put("studentNo", value(row, "no"));
        error.put("message", message);

        errors.add(error);
    }
}
