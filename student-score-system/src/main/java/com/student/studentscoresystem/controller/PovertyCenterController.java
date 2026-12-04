package com.student.studentscoresystem.controller;

import com.student.studentscoresystem.common.Result;
import com.student.studentscoresystem.service.PovertyCenterPermissionService;
import com.student.studentscoresystem.service.PovertyCenterService;
import com.student.studentscoresystem.vo.PovertyActivityVO;
import com.student.studentscoresystem.vo.PovertyAwardVO;
import com.student.studentscoresystem.vo.PovertyGradeRankVO;
import com.student.studentscoresystem.vo.PovertyStudentVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * =========================================================
 * 贫困生管理（仅指定辅导员可见）
 * =========================================================
 *
 * 功能：
 *
 * 1. 困难学生名单导入（困难 / 特殊困难）；
 * 2. 贫困生参加活动情况导入与查看；
 * 3. 贫困生获奖情况查看；
 * 4. 学习成绩 / 综测成绩导入与班级、专业排名查看。
 *
 * 所有权限以后端判定为准，其它角色即使直接调用接口也会被拒绝。
 * =========================================================
 */
@RestController
@RequestMapping("/povertyCenter")
public class PovertyCenterController {

    private final PovertyCenterService povertyCenterService;

    private final PovertyCenterPermissionService permissionService;

    public PovertyCenterController(
            PovertyCenterService povertyCenterService,
            PovertyCenterPermissionService permissionService
    ) {

        this.povertyCenterService = povertyCenterService;
        this.permissionService = permissionService;
    }

    /**
     * 当前账号是否可以使用贫困生管理（前端据此显示菜单）
     */
    @GetMapping("/permission")
    public Result<Map<String, Object>> permission(
            HttpServletRequest request
    ) {

        Map<String, Object> data = new HashMap<>();

        Long userId = currentUserId(request);

        data.put(
                "canManage",
                userId != null && permissionService.canManagePoverty(userId)
        );

        data.put("canManageGrades", permissionService.canManageGrades(userId));

        /* 删除整个学期成绩：仅管理员 */
        data.put("canDeleteSemester", permissionService.canDeleteGrades(userId));

        return Result.success(data);
    }

    /* =========================================================
     * 困难学生名单
     * ========================================================= */

    @GetMapping("/students")
    public Result<List<PovertyStudentVO>> students(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "level", required = false) Integer level,
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.listStudents(
                            currentUserId(request),
                            keyword,
                            level
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    @GetMapping("/students/template")
    public void studentsTemplate(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        download(
                response,
                "困难学生名单导入模板.xlsx",
                () -> povertyCenterService.buildStudentTemplate(
                        currentUserId(request)
                )
        );
    }

    @PostMapping("/students/import")
    public Result<Map<String, Object>> importStudents(
            @RequestParam("file") MultipartFile file,
            @RequestParam(
                    value = "mode",
                    required = false,
                    defaultValue = "replace"
            ) String mode,
            HttpServletRequest request
    ) {

        boolean replace = !"append".equalsIgnoreCase(
                mode == null ? "" : mode.trim()
        );

        return runImport(
                () -> povertyCenterService.importStudents(
                        currentUserId(request),
                        file,
                        replace
                )
        );
    }

    /**
     * 修改单个学生的困难级别
     */
    @PutMapping("/students/{studentId}/level")
    public Result<Map<String, Object>> updateStudentLevel(
            @PathVariable("studentId") Long studentId,
            @RequestParam("level") Integer level,
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.updateStudentLevel(
                            currentUserId(request),
                            studentId,
                            level
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    /**
     * 从困难学生名单中移除单个学生
     */
    @DeleteMapping("/students/{studentId}")
    public Result<Map<String, Object>> removeStudent(
            @PathVariable("studentId") Long studentId,
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.removeStudent(
                            currentUserId(request),
                            studentId
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    /* =========================================================
     * 参加活动情况
     * ========================================================= */

    @GetMapping("/activities")
    public Result<List<PovertyActivityVO>> activities(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "activityName", required = false) String activityName,
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.listActivities(
                            currentUserId(request),
                            keyword,
                            activityName
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    /**
     * 已导入的活动名称（用于筛选）
     */
    @GetMapping("/activities/names")
    public Result<List<String>> activityNames(
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.listActivityNames(
                            currentUserId(request)
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    /**
     * 追加活动：下载参与学生模板
     */
    @GetMapping("/activities/append/template")
    public void activityAppendTemplate(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        download(
                response,
                "活动参与学生导入模板.xlsx",
                () -> povertyCenterService.buildActivityAppendTemplate(
                        currentUserId(request)
                )
        );
    }

    /**
     * 追加活动：把表格里的学生追加到指定活动
     */
    @PostMapping("/activities/append")
    public Result<Map<String, Object>> appendActivity(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "activityName", required = false) String activityName,
            @RequestParam(value = "activityDate", required = false) String activityDate,
            HttpServletRequest request
    ) {

        return runImport(
                () -> povertyCenterService.appendActivity(
                        currentUserId(request),
                        activityName,
                        activityDate,
                        file
                )
        );
    }

    /**
     * 删除单条活动参与记录
     */
    @DeleteMapping("/activities/{id}")
    public Result<Map<String, Object>> deleteActivity(
            @PathVariable("id") Long id,
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.deleteActivity(
                            currentUserId(request),
                            id
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    @GetMapping("/activities/template")
    public void activitiesTemplate(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        download(
                response,
                "贫困生参加活动情况模板.xlsx",
                () -> povertyCenterService.buildActivityTemplate(
                        currentUserId(request)
                )
        );
    }

    @PostMapping("/activities/import")
    public Result<Map<String, Object>> importActivities(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request
    ) {

        return runImport(
                () -> povertyCenterService.importActivities(
                        currentUserId(request),
                        file
                )
        );
    }

    /* =========================================================
     * 获奖情况
     * ========================================================= */

    @GetMapping("/awards")
    public Result<List<PovertyAwardVO>> awards(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "projectType", required = false) String projectType,
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.listAwards(
                            currentUserId(request),
                            keyword,
                            projectType
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    /* =========================================================
     * 成绩与排名
     * ========================================================= */

    @GetMapping("/grades")
    public Result<List<PovertyGradeRankVO>> grades(
            @RequestParam(value = "semester", required = false) String semester,
            @RequestParam(value = "keyword", required = false) String keyword,
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.listGrades(
                            currentUserId(request),
                            semester,
                            keyword
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    @GetMapping("/grades/semesters")
    public Result<List<String>> semesters(
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.listSemesters(
                            currentUserId(request)
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    /**
     * 删除整个学期的成绩与排名（仅管理员）
     */
    @DeleteMapping("/grades/semester")
    public Result<Map<String, Object>> deleteSemesterGrades(
            @RequestParam(value = "semester", required = false) String semester,
            HttpServletRequest request
    ) {

        try {

            return Result.success(
                    povertyCenterService.deleteGradesBySemester(
                            currentUserId(request),
                            semester
                    )
            );

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());
        }
    }

    @GetMapping("/grades/template")
    public void gradesTemplate(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        download(
                response,
                "学生成绩导入模板.xlsx",
                () -> povertyCenterService.buildGradeTemplate(
                        currentUserId(request)
                )
        );
    }

    @PostMapping("/grades/import")
    public Result<Map<String, Object>> importGrades(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request
    ) {

        return runImport(
                () -> povertyCenterService.importGrades(
                        currentUserId(request),
                        file
                )
        );
    }

    /* =========================================================
     * 内部工具
     * ========================================================= */

    private Result<Map<String, Object>> runImport(
            ImportAction action
    ) {

        try {

            return Result.success(action.run());

        } catch (IllegalArgumentException | SecurityException e) {

            return Result.fail(e.getMessage());

        } catch (Exception e) {

            return Result.error("导入失败：" + e.getMessage());
        }
    }

    private void download(
            HttpServletResponse response,
            String fileName,
            ContentBuilder builder
    ) throws IOException {

        byte[] content;

        try {

            content = builder.build();

        } catch (IllegalArgumentException | SecurityException e) {

            writeDownloadError(response, e.getMessage());
            return;
        }

        String encoded = URLEncoder.encode(
                fileName,
                StandardCharsets.UTF_8
        ).replace("+", "%20");

        response.setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        );

        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        response.setHeader(
                "Content-Disposition",
                "attachment;filename*=UTF-8''" + encoded
        );

        response.setContentLength(content.length);

        response.getOutputStream().write(content);

        response.flushBuffer();
    }

    private void writeDownloadError(
            HttpServletResponse response,
            String message
    ) throws IOException {

        response.reset();

        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        response.setContentType("application/json;charset=UTF-8");

        String safe = message == null
                ? "下载模板失败"
                : message
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");

        response.getWriter().write(
                "{\"code\":400,\"message\":\""
                        + safe
                        + "\",\"data\":null}"
        );
    }

    private Long currentUserId(HttpServletRequest request) {

        Object userId = request.getAttribute("userId");

        if (userId == null) {
            return null;
        }

        try {

            return Long.valueOf(userId.toString());

        } catch (Exception e) {

            return null;
        }
    }

    @FunctionalInterface
    private interface ContentBuilder {

        byte[] build();
    }

    @FunctionalInterface
    private interface ImportAction {

        Map<String, Object> run();
    }
}
