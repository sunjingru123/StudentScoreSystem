package com.student.studentscoresystem.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.student.studentscoresystem.common.Result;
import com.student.studentscoresystem.dto.BatchFinalAuditDTO;
import com.student.studentscoresystem.dto.BatchPreliminaryAuditDTO;
import com.student.studentscoresystem.entity.*;
import com.student.studentscoresystem.mapper.*;
import com.student.studentscoresystem.service.CertificateBatchAuditService;
import com.student.studentscoresystem.service.CertificateScoreFinalizeService;
import com.student.studentscoresystem.service.ScoreManagerPermissionService;
import com.student.studentscoresystem.utils.JwtUtil;
import com.student.studentscoresystem.vo.BatchAuditResultVO;
import com.student.studentscoresystem.vo.ScoreApplyVO;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.student.studentscoresystem.utils.ClassNameUtils;

@RestController
@RequestMapping("/scoreApply")
public class ScoreApplyController {

    private final ScoreApplyMapper scoreApplyMapper;

    private final SysUserMapper sysUserMapper;

    private final ScoreRuleMapper scoreRuleMapper;

    private final ObjectMapper objectMapper;

    private final SysUserDepartmentMapper userDepartmentMapper;

    private final DepartmentMapper departmentMapper;

    private final CertificateScoreFinalizeService certificateScoreFinalizeService;

    private final CertificateBatchAuditService certificateBatchAuditService;

    private final ScoreManagerPermissionService scoreManagerPermissionService;

    private final NoticeMessageMapper noticeMessageMapper;

    public ScoreApplyController(
            ScoreApplyMapper scoreApplyMapper,
            SysUserMapper sysUserMapper,
            ScoreRuleMapper scoreRuleMapper,
            ObjectMapper objectMapper,
            SysUserDepartmentMapper userDepartmentMapper,
            DepartmentMapper departmentMapper,
            CertificateScoreFinalizeService certificateScoreFinalizeService,
            CertificateBatchAuditService certificateBatchAuditService,
            ScoreManagerPermissionService scoreManagerPermissionService,
            NoticeMessageMapper noticeMessageMapper
    ) {

        this.scoreApplyMapper =
                scoreApplyMapper;

        this.sysUserMapper =
                sysUserMapper;

        this.scoreRuleMapper =
                scoreRuleMapper;

        this.objectMapper =
                objectMapper;

        this.userDepartmentMapper =
                userDepartmentMapper;

        this.departmentMapper =
                departmentMapper;

        this.certificateScoreFinalizeService =
                certificateScoreFinalizeService;

        this.certificateBatchAuditService =
                certificateBatchAuditService;

        this.scoreManagerPermissionService =
                scoreManagerPermissionService;

        this.noticeMessageMapper =
                noticeMessageMapper;
    }


    /**
     * ========================================================
     * 审核结果消息通知
     *
     * 档案部初审 / 终审结束后，给提交申报的学生发一条消息，
     * 驳回原因随消息一并下发，学生可在「消息通知」里看到。
     * ========================================================
     */
    private void sendCertificateNotice(
            ScoreApply apply,
            boolean pass,
            String stageText,
            Long senderId
    ) {

        if (apply == null
                || apply.getStudentId() == null
                || noticeMessageMapper == null) {

            return;
        }

        String projectName =
                certificateProjectName(
                        apply.getDescription()
                );

        String content;

        if (pass) {

            content = "你的个人证书申报「"
                    + projectName
                    + "」"
                    + stageText
                    + "已通过";

            if (apply.getApplyScore() != null) {

                content += "，认定 "
                        + apply.getApplyScore()
                        + " 分";
            }

        } else {

            content = "你的个人证书申报「"
                    + projectName
                    + "」"
                    + stageText
                    + "被驳回，请查看申报记录或联系档案部了解原因";
        }

        try {

            NoticeMessage message =
                    new NoticeMessage();

            message.setTitle("个人证书申报审核通知");

            message.setContent(content);

            message.setSenderId(senderId);

            message.setReceiverId(apply.getStudentId());

            message.setReadStatus(0);

            message.setCreateTime(LocalDateTime.now());

            noticeMessageMapper.insert(message);

        } catch (Exception e) {

            /*
             * 通知失败不影响审核结果
             */
            e.printStackTrace();
        }
    }

    private String certificateProjectName(
            String description
    ) {

        if (description == null || description.isBlank()) {

            return "个人证书申报";
        }

        try {

            JsonNode node =
                    objectMapper.readTree(description);

            JsonNode name = node.get("awardName");

            if (name != null
                    && !name.isNull()
                    && !name.asText().isBlank()) {

                return name.asText();
            }

        } catch (Exception ignored) {

            /* 兼容旧数据 */
        }

        return "个人证书申报";
    }

    /**
     * ========================================================
     * 获取当前登录用户ID
     * ========================================================
     */
    private Long getCurrentUserId(
            HttpServletRequest request
    ) {

        String token =
                request.getHeader("Authorization");

        if (
                token == null
                        || !token.startsWith("Bearer ")
        ) {

            throw new IllegalArgumentException(
                    "请先登录"
            );
        }

        try {

            Claims claims =
                    JwtUtil.parseToken(
                            token.substring(7)
                    );

            Object userId =
                    claims.get("userId");

            if (userId == null) {

                throw new IllegalArgumentException(
                        "登录状态无效"
                );
            }

            return Long.valueOf(
                    userId.toString()
            );

        } catch (Exception e) {

            throw new IllegalArgumentException(
                    "登录状态无效，请重新登录"
            );
        }
    }

    /**
     * ========================================================
     * 判断是否为档案部干事 / 副部长 / 部长
     * ========================================================
     */
    private boolean isArchiveDepartmentMember(
            Long userId
    ) {

        if (userId == null) {
            return false;
        }

        List<SysUserDepartment> relations =
                userDepartmentMapper.selectList(
                        new LambdaQueryWrapper<SysUserDepartment>()
                                .eq(
                                        SysUserDepartment::getUserId,
                                        userId
                                )
                                .eq(
                                        SysUserDepartment::getStatus,
                                        (short) 1
                                )
                                .in(
                                        SysUserDepartment::getPositionLevel,
                                        List.of(
                                                "干事",
                                                "副部长",
                                                "部长"
                                        )
                                )
                );

        if (
                relations == null
                        || relations.isEmpty()
        ) {

            return false;
        }

        for (
                SysUserDepartment relation :
                relations
        ) {

            if (
                    relation == null
                            || relation.getDepartmentId() == null
            ) {
                continue;
            }

            Department department =
                    departmentMapper.selectById(
                            relation.getDepartmentId()
                    );

            if (
                    department != null
                            &&
                            Short.valueOf((short) 1)
                                    .equals(
                                            department.getStatus()
                                    )
                            &&
                            "档案部".equals(
                                    department.getName()
                            )
            ) {

                return true;
            }
        }

        return false;
    }

    /**
     * ========================================================
     * 判断是否为档案部副部长 / 部长
     *
     * 只有副部长、部长可以终审
     * ========================================================
     */
    private boolean isArchiveFinalReviewer(
            Long userId
    ) {

        if (userId == null) {
            return false;
        }

        List<SysUserDepartment> relations =
                userDepartmentMapper.selectList(
                        new LambdaQueryWrapper<SysUserDepartment>()
                                .eq(
                                        SysUserDepartment::getUserId,
                                        userId
                                )
                                .eq(
                                        SysUserDepartment::getStatus,
                                        (short) 1
                                )
                                .in(
                                        SysUserDepartment::getPositionLevel,
                                        List.of(
                                                "副部长",
                                                "部长"
                                        )
                                )
                );

        if (
                relations == null
                        || relations.isEmpty()
        ) {

            return false;
        }

        for (
                SysUserDepartment relation :
                relations
        ) {

            if (
                    relation == null
                            || relation.getDepartmentId() == null
            ) {
                continue;
            }

            Department department =
                    departmentMapper.selectById(
                            relation.getDepartmentId()
                    );

            if (
                    department != null
                            &&
                            Short.valueOf((short) 1)
                                    .equals(
                                            department.getStatus()
                                    )
                            &&
                            "档案部".equals(
                                    department.getName()
                            )
            ) {

                return true;
            }
        }

        return false;
    }

    /**
     * ========================================================
     * 学生查询自己的个人证书申报记录
     * ========================================================
     */
    @GetMapping("/my")
    public Result<List<ScoreApplyVO>> myList(
            @RequestParam(value = "projectType", required = false)
            String projectType,
            HttpServletRequest request
    ) {

        Long currentStudentId;

        try {

            currentStudentId =
                    getCurrentUserId(request);

        } catch (Exception e) {

            return Result.fail(
                    e.getMessage()
            );
        }

        List<ScoreApply> applies =
                scoreApplyMapper.selectList(
                        new LambdaQueryWrapper<ScoreApply>()
                                .eq(
                                        ScoreApply::getStudentId,
                                        currentStudentId
                                )
                                .eq(
                                        ScoreApply::getApplyType,
                                        "CERTIFICATE"
                                )
                                /*
                                 * 不传 projectType 时返回全部板块
                                 * （个人证书 / 科研 / 大创）
                                 */
                                .eq(
                                        projectType != null
                                                && !projectType.isBlank(),
                                        ScoreApply::getProjectType,
                                        projectType == null
                                                ? null
                                                : projectType.trim().toUpperCase()
                                )
                                .orderByDesc(
                                        ScoreApply::getCreateTime
                                )
                );

        List<ScoreApplyVO> voList =
                new ArrayList<>();

        for (
                ScoreApply apply :
                applies
        ) {

            voList.add(
                    convertToVO(apply)
            );
        }

        return Result.success(
                voList
        );
    }

    /**
     * ========================================================
     * 学生提交个人证书申报
     * ========================================================
     *
     * 学生不能填写：
     *
     * ruleId
     * applyScore
     * score
     * studentId
     *
     * 最终分值由档案部初审人员确定。
     */
    @PostMapping("/add")
    public Result<Void> add(
            @RequestBody JsonNode data,
            HttpServletRequest request
    ) {

        Long currentStudentId;

        try {

            currentStudentId =
                    getCurrentUserId(request);

        } catch (Exception e) {

            return Result.fail(
                    e.getMessage()
            );
        }

        if (data == null) {

            return Result.error(
                    "申报数据不能为空"
            );
        }

        /*
         * =====================================================
         * 获取个人证书字段
         * =====================================================
         */

        String awardCategory =
                getText(
                        data,
                        "awardCategory"
                );

        String awardName =
                getText(
                        data,
                        "awardName"
                );

        String awardLevel =
                getText(
                        data,
                        "awardLevel"
                );

        String awardGrade =
                getText(
                        data,
                        "awardGrade"
                );

        String awardGradeOther =
                getText(
                        data,
                        "awardGradeOther"
                );

        String awardTime =
                getText(
                        data,
                        "awardTime"
                );

        String awardType =
                getText(
                        data,
                        "awardType"
                );

        String hasCertificate =
                getText(
                        data,
                        "hasCertificate"
                );

        String certificateReason =
                getText(
                        data,
                        "certificateReason"
                );

        String description =
                getText(
                        data,
                        "description"
                );

        String materialFile =
                getText(
                        data,
                        "materialFile"
                );

        /*
         * =====================================================
         * 申报板块
         *
         * AWARD（默认）= 个人证书
         * RESEARCH     = 科研申报
         * INNOVATION   = 大创项目申报
         * =====================================================
         */

        String projectType = getText(data, "projectType");

        if (projectType == null || projectType.isBlank()) {
            projectType = "AWARD";
        } else {
            projectType = projectType.trim().toUpperCase();
        }

        boolean projectApply =
                "RESEARCH".equals(projectType)
                        || "INNOVATION".equals(projectType);

        if (!projectApply && !"AWARD".equals(projectType)) {

            return Result.error("申报板块无效");
        }

        if (!projectApply) {

        /*
         * =====================================================
         * 获奖类别
         * =====================================================
         */

        if (
                awardCategory == null
                        || awardCategory.isBlank()
        ) {

            return Result.error(
                    "请选择获奖类别"
            );
        }

        if (
                !(
                        "A".equals(awardCategory)
                                ||
                                "B".equals(awardCategory)
                                ||
                                "C".equals(awardCategory)
                                ||
                                "OTHER".equals(awardCategory)
                )
        ) {

            return Result.error(
                    "获奖类别无效"
            );
        }

        /*
         * =====================================================
         * 获奖名称
         * =====================================================
         */

        if (
                awardName == null
                        || awardName.isBlank()
        ) {

            return Result.error(
                    "请输入获奖名称"
            );
        }

        /*
         * =====================================================
         * 获奖级别
         * =====================================================
         */

        if (
                awardLevel == null
                        || awardLevel.isBlank()
        ) {

            return Result.error(
                    "请选择获奖级别"
            );
        }

        if (
                !(
                        "国家级".equals(awardLevel)
                                ||
                                "省级".equals(awardLevel)
                                ||
                                "市级".equals(awardLevel)
                                ||
                                "校级".equals(awardLevel)
                                ||
                                "院级".equals(awardLevel)
                )
        ) {

            return Result.error(
                    "获奖级别无效"
            );
        }

        /*
         * =====================================================
         * 获奖等级
         * =====================================================
         */

        if (
                awardGrade == null
                        || awardGrade.isBlank()
        ) {

            return Result.error(
                    "请选择获奖等级"
            );
        }

        if (
                !(
                        "一等奖".equals(awardGrade)
                                ||
                                "二等奖".equals(awardGrade)
                                ||
                                "三等奖".equals(awardGrade)
                                ||
                                "优秀奖".equals(awardGrade)
                                ||
                                "OTHER".equals(awardGrade)
                )
        ) {

            return Result.error(
                    "获奖等级无效"
            );
        }

        if (
                "OTHER".equals(awardGrade)
        ) {

            if (
                    awardGradeOther == null
                            || awardGradeOther.isBlank()
            ) {

                return Result.error(
                        "请输入其他获奖等级"
                );
            }
        }

        /*
         * =====================================================
         * 获奖时间
         * =====================================================
         */

        if (
                awardTime == null
                        || awardTime.isBlank()
        ) {

            return Result.error(
                    "请选择获奖时间"
            );
        }

        /*
         * =====================================================
         * 奖项类型
         * =====================================================
         */

        if (
                awardType == null
                        || awardType.isBlank()
        ) {

            return Result.error(
                    "请选择奖项类型"
            );
        }

        if (
                !(
                        "个人奖".equals(awardType)
                                ||
                                "团体奖".equals(awardType)
                )
        ) {

            return Result.error(
                    "奖项类型无效"
            );
        }

        /*
         * =====================================================
         * 获奖凭证
         * =====================================================
         */

        if (
                hasCertificate == null
                        || hasCertificate.isBlank()
        ) {

            return Result.error(
                    "请选择是否有获奖凭证"
            );
        }

        if (
                !(
                        "YES".equals(hasCertificate)
                                ||
                                "NO".equals(hasCertificate)
                )
        ) {

            return Result.error(
                    "获奖凭证选项无效"
            );
        }

        if (
                "YES".equals(hasCertificate)
        ) {

            if (
                    materialFile == null
                            || materialFile.isBlank()
            ) {

                return Result.error(
                        "有获奖凭证时必须上传凭证材料"
                );
            }
        }

        if (
                "NO".equals(hasCertificate)
        ) {

            if (
                    certificateReason == null
                            || certificateReason.isBlank()
            ) {

                return Result.error(
                        "没有获奖凭证时必须填写原因"
                );
            }
        }

        } /* 个人证书校验结束 */

        /*
         * =====================================================
         * 科研 / 大创申报校验
         *
         * 字段沿用同一条 score_apply 记录：
         *   awardName   = 项目名称
         *   awardLevel  = 项目级别
         *   awardGrade  = 本人角色 / 成果形式
         *   awardTime   = 立项 / 发表时间
         * =====================================================
         */

        if (projectApply) {

            boolean research = "RESEARCH".equals(projectType);

            if (awardName == null || awardName.isBlank()) {

                return Result.error(
                        "RESEARCH".equals(projectType)
                                ? "请输入科研项目 / 成果名称"
                                : "请输入大创项目名称"
                );
            }

            if (awardName.trim().length() > 200) {

                return Result.error("项目名称不能超过 200 个字符");
            }

            /*
             * 科研申报不要求项目级别；大创仍需选择级别
             */
            if (research) {

                awardLevel = "";

            } else {

                if (awardLevel == null || awardLevel.isBlank()) {

                    return Result.error("请选择项目级别");
                }

                if (!("国家级".equals(awardLevel)
                        || "省级".equals(awardLevel)
                        || "校级".equals(awardLevel)
                        || "院级".equals(awardLevel))) {

                    return Result.error("项目级别无效");
                }
            }

            /*
             * 科研申报不再要求本人角色；大创仍需选择角色
             */
            if (research) {

                awardGrade = "";
                awardGradeOther = "";

            } else if (awardGrade == null || awardGrade.isBlank()) {

                return Result.error("请选择本人在项目中的角色");
            }

            if (awardTime == null || awardTime.isBlank()) {

                return Result.error(
                        "RESEARCH".equals(projectType)
                                ? "请选择成果时间"
                                : "请选择立项时间"
                );
            }

            /*
             * 科研分三类：论文 / 专利 / 软著；大创不分类型
             */
            if (research) {

                if (!("论文".equals(awardCategory)
                        || "专利".equals(awardCategory)
                        || "软著".equals(awardCategory))) {

                    return Result.error("请选择科研成果类型：论文 / 专利 / 软著");
                }

            } else {

                awardCategory = "OTHER";
            }

            if (awardType == null || awardType.isBlank()) {

                awardType = "RESEARCH".equals(projectType)
                        ? "科研"
                        : "大创";
            }

            if (hasCertificate == null || hasCertificate.isBlank()) {
                hasCertificate = "NO";
            }

            if (!("YES".equals(hasCertificate)
                    || "NO".equals(hasCertificate))) {

                return Result.error("凭证选项无效");
            }

            if ("YES".equals(hasCertificate)
                    && (materialFile == null || materialFile.isBlank())) {

                return Result.error("有凭证时必须上传凭证材料");
            }

            if ("NO".equals(hasCertificate)
                    && (certificateReason == null
                    || certificateReason.isBlank())) {

                return Result.error("没有凭证时必须填写原因");
            }
        }

        /*
         * =====================================================
         * 打包个人证书信息
         * =====================================================
         */

        CertificateDescription certificate =
                new CertificateDescription();

        certificate.awardCategory =
                awardCategory;

        certificate.awardName =
                awardName;

        certificate.awardLevel =
                awardLevel;

        certificate.awardGrade =
                awardGrade;

        certificate.awardGradeOther =
                awardGradeOther;

        certificate.awardTime =
                awardTime;

        certificate.awardType =
                awardType;

        certificate.hasCertificate =
                hasCertificate;

        certificate.certificateReason =
                certificateReason;

        certificate.description =
                description;

        String descriptionJson;

        try {

            descriptionJson =
                    objectMapper.writeValueAsString(
                            certificate
                    );

        } catch (
                JsonProcessingException e
        ) {

            e.printStackTrace();

            return Result.error(
                    "证书信息保存失败"
            );
        }

        /*
         * =====================================================
         * 创建申请
         * =====================================================
         */

        ScoreApply apply =
                new ScoreApply();

        apply.setStudentId(
                currentStudentId
        );

        apply.setApplyType(
                "CERTIFICATE"
        );

        /*
         * 申报板块：个人证书 / 科研 / 大创
         * 三者共用同一套审核流程
         */
        apply.setProjectType(
                projectType
        );

        /*
         * 学生不能填写分值
         */
        apply.setApplyScore(
                null
        );

        apply.setActivityId(
                null
        );

        /*
         * 个人证书暂不绑定规则
         */
        apply.setRuleId(
                null
        );

        apply.setMaterialFile(
                "YES".equals(hasCertificate)
                        ? materialFile
                        : null
        );

        apply.setDescription(
                descriptionJson
        );

        /*
         * 0 = 待初审
         */
        apply.setStatus(
                (short) 0
        );

        apply.setPreliminaryStatus(
                (short) 0
        );

        apply.setFinalStatus(
                (short) 0
        );

        apply.setCreateTime(
                LocalDateTime.now()
        );

        apply.setUpdateTime(
                LocalDateTime.now()
        );

        try {

            int result =
                    scoreApplyMapper.insert(
                            apply
                    );

            if (result > 0) {

                return Result.success(
                        null
                );
            }

            return Result.error(
                    "提交失败"
            );

        } catch (
                Exception e
        ) {

            e.printStackTrace();

            return Result.error(
                    "数据库写入失败：" +
                            e.getMessage()
            );
        }
    }

    /**
     * ========================================================
     * 档案部查询所有个人证书申请
     * ========================================================
     */
    @GetMapping("/list")
    public Result<Page<ScoreApplyVO>> list(
            @RequestParam(
                    defaultValue = "1"
            )
            long pageNum,

            @RequestParam(
                    defaultValue = "10"
            )
            long pageSize,

            @RequestParam(
                    required = false
            )
            String studentNo,

            @RequestParam(
                    required = false
            )
            String className,

            @RequestParam(
                    required = false
            )
            String awardCategory,

            @RequestParam(
                    required = false
            )
            String hasCertificate,

            @RequestParam(
                    required = false
            )
            Integer status
    ) {

        List<Long> studentIds =
                null;

        /*
         * =====================================================
         * 根据学生信息筛选
         * =====================================================
         */

        if (
                (
                        studentNo != null
                                &&
                                !studentNo.isBlank()
                )
                        ||
                        (
                                className != null
                                        &&
                                        !className.isBlank()
                        )
        ) {

            LambdaQueryWrapper<SysUser>
                    userWrapper =
                    new LambdaQueryWrapper<>();

            if (
                    studentNo != null
                            && !studentNo.isBlank()
            ) {

                userWrapper.like(
                        SysUser::getStudentNo,
                        studentNo
                );
            }

            if (
                    className != null
                            && !className.isBlank()
            ) {

                userWrapper.like(
                        SysUser::getClassName,
                        className
                );
            }

            List<SysUser> users =
                    sysUserMapper.selectList(
                            userWrapper
                    );

            studentIds =
                    new ArrayList<>();

            for (
                    SysUser user :
                    users
            ) {

                studentIds.add(
                        user.getId()
                );
            }

            if (
                    studentIds.isEmpty()
            ) {

                Page<ScoreApplyVO> emptyPage =
                        new Page<>(
                                pageNum,
                                pageSize,
                                0
                        );

                emptyPage.setRecords(
                        new ArrayList<>()
                );

                return Result.success(
                        emptyPage
                );
            }
        }

        /*
         * =====================================================
         * 查询申请
         * =====================================================
         */

        LambdaQueryWrapper<ScoreApply>
                wrapper =
                new LambdaQueryWrapper<>();

        wrapper.eq(
                ScoreApply::getApplyType,
                "CERTIFICATE"
        );

        /*
         * 比赛筛选只看个人获奖，
         * 科研 / 大创申报不计入比赛维度
         */
        wrapper.eq(
                ScoreApply::getProjectType,
                "AWARD"
        );

        if (
                studentIds != null
        ) {

            wrapper.in(
                    ScoreApply::getStudentId,
                    studentIds
            );
        }

        if (
                status != null
        ) {

            wrapper.eq(
                    ScoreApply::getStatus,
                    status.shortValue()
            );
        }

        wrapper.orderByDesc(
                ScoreApply::getCreateTime
        );

        Page<ScoreApply> page =
                new Page<>(
                        pageNum,
                        pageSize
                );

        Page<ScoreApply> applyPage =
                scoreApplyMapper.selectPage(
                        page,
                        wrapper
                );

        List<ScoreApplyVO> voList =
                new ArrayList<>();

        for (
                ScoreApply apply :
                applyPage.getRecords()
        ) {

            ScoreApplyVO vo =
                    convertToVO(
                            apply
                    );

            if (
                    awardCategory != null
                            &&
                            !awardCategory.isBlank()
            ) {

                if (
                        !awardCategory.equals(
                                vo.getAwardCategory()
                        )
                ) {

                    continue;
                }
            }

            if (
                    hasCertificate != null
                            &&
                            !hasCertificate.isBlank()
            ) {

                if (
                        !hasCertificate.equals(
                                vo.getHasCertificate()
                        )
                ) {

                    continue;
                }
            }

            voList.add(
                    vo
            );
        }

        Page<ScoreApplyVO> voPage =
                new Page<>(
                        applyPage.getCurrent(),
                        applyPage.getSize(),
                        applyPage.getTotal()
                );

        voPage.setRecords(
                voList
        );

        return Result.success(
                voPage
        );
    }

    /**
     * ========================================================
     * 辅导员端：比赛（个人证书）筛选列表
     *
     * 筛选维度：
     *   1. 获奖级别 awardLevel（国家级 / 省级 / 校级 / 院级）
     *   2. 获奖类别 awardCategory（A / B / C / OTHER）
     *   3. 困难学生 povertyStatus（1 = 困难学生，0 = 普通学生）
     *   4. 关键字 keyword（学号 / 姓名 / 班级）
     *
     * 权限：辅导员 / 高级辅导员 / 教师 / 档案部部长·副部长 / 管理员，
     *      以后端判定为准，不依赖前端路由。
     * ========================================================
     */
    @GetMapping("/contest/list")
    public Result<Page<ScoreApplyVO>> contestList(
            @RequestParam(
                    defaultValue = "1"
            )
            long pageNum,

            @RequestParam(
                    defaultValue = "10"
            )
            long pageSize,

            @RequestParam(
                    required = false
            )
            String keyword,

            @RequestParam(
                    required = false
            )
            String awardLevel,

            @RequestParam(
                    required = false
            )
            String awardCategory,

            @RequestParam(
                    required = false
            )
            String povertyStatus,

            HttpServletRequest request
    ) {

        Long currentUserId =
                getCurrentUserId(
                        request
                );


        if (
                !scoreManagerPermissionService
                        .canViewContestList(currentUserId)
        ) {

            return Result.fail(
                    "你不是辅导员或档案部成员，没有查看比赛汇总的权限"
            );
        }


        if (
                pageNum < 1
        ) {

            pageNum = 1;
        }


        if (
                pageSize < 1
                        ||
                        pageSize > 200
        ) {

            pageSize = 10;
        }


        /*
         * =====================================================
         * 先按学生条件筛出候选学生 ID
         * =====================================================
         */

        List<Long> studentIds =
                resolveContestStudentIds(
                        keyword,
                        parsePovertyStatus(povertyStatus)
                );


        if (
                studentIds != null
                        &&
                        studentIds.isEmpty()
        ) {

            Page<ScoreApplyVO> emptyPage =
                    new Page<>(
                            pageNum,
                            pageSize,
                            0
                    );

            emptyPage.setRecords(
                    new ArrayList<>()
            );

            return Result.success(
                    emptyPage
            );
        }


        LambdaQueryWrapper<ScoreApply>
                wrapper =
                new LambdaQueryWrapper<>();

        wrapper.eq(
                ScoreApply::getApplyType,
                "CERTIFICATE"
        );


        /*
         * 只统计「终审通过」的申报：
         *
         * status = 1 表示整个证书审核流程已完成（终审通过），
         * 待审核（0）与已驳回（2）都不计入比赛汇总。
         */
        wrapper.eq(
                ScoreApply::getStatus,
                (short) 1
        );


        if (
                studentIds != null
        ) {

            wrapper.in(
                    ScoreApply::getStudentId,
                    studentIds
            );
        }


        wrapper.orderByDesc(
                ScoreApply::getCreateTime
        );


        /*
         * =====================================================
         * 获奖级别 / 类别存在 description JSON 中，
         * 需要加载后在内存中过滤：
         *
         * 此时先取出全部候选再分页，保证总数与列表一致。
         * =====================================================
         */

        boolean needManualFilter =
                hasText(awardLevel)
                        ||
                        hasText(awardCategory);


        if (
                !needManualFilter
        ) {

            Page<ScoreApply> page =
                    new Page<>(
                            pageNum,
                            pageSize
                    );

            Page<ScoreApply> applyPage =
                    scoreApplyMapper.selectPage(
                            page,
                            wrapper
                    );

            Map<Long, SysUser> userMap =
                    loadUsers(
                            applyPage.getRecords()
                    );

            List<ScoreApplyVO> voList =
                    new ArrayList<>();

            for (
                    ScoreApply apply :
                    applyPage.getRecords()
            ) {

                voList.add(
                        convertToVO(
                                apply,
                                userMap
                        )
                );
            }


            Page<ScoreApplyVO> voPage =
                    new Page<>(
                            applyPage.getCurrent(),
                            applyPage.getSize(),
                            applyPage.getTotal()
                    );

            voPage.setRecords(
                    voList
            );

            return Result.success(
                    voPage
            );
        }


        List<ScoreApply> applies =
                scoreApplyMapper.selectList(
                        wrapper
                );

        Map<Long, SysUser> userMap =
                loadUsers(
                        applies
                );

        List<ScoreApplyVO> filtered =
                new ArrayList<>();


        for (
                ScoreApply apply :
                applies
        ) {

            ScoreApplyVO vo =
                    convertToVO(
                            apply,
                            userMap
                    );

            if (
                    hasText(awardLevel)
                            &&
                            !awardLevel.trim().equals(
                                    vo.getAwardLevel()
                            )
            ) {

                continue;
            }


            if (
                    hasText(awardCategory)
                            &&
                            !awardCategory.trim().equals(
                                    vo.getAwardCategory()
                            )
            ) {

                continue;
            }


            filtered.add(
                    vo
            );
        }


        long from =
                (pageNum - 1) * pageSize;

        List<ScoreApplyVO> records =
                new ArrayList<>();


        if (
                from < filtered.size()
        ) {

            long to =
                    Math.min(
                            filtered.size(),
                            from + pageSize
                    );

            records =
                    new ArrayList<>(
                            filtered.subList(
                                    (int) from,
                                    (int) to
                            )
                    );
        }


        Page<ScoreApplyVO> voPage =
                new Page<>(
                        pageNum,
                        pageSize,
                        filtered.size()
                );

        voPage.setRecords(
                records
        );

        return Result.success(
                voPage
        );
    }


    /**
     * 解析困难学生筛选参数
     *
     * 空值 / 非法值返回 null，表示不按困难学生过滤。
     */
    private Integer parsePovertyStatus(
            String value
    ) {

        if (
                !hasText(value)
        ) {

            return null;
        }


        try {

            int parsed =
                    Integer.parseInt(
                            value.trim()
                    );


            if (
                    parsed == 0
                            ||
                            parsed == 1
            ) {

                return parsed;
            }

        } catch (NumberFormatException e) {

            return null;
        }


        return null;
    }


    /**
     * ========================================================
     * 按学号 / 姓名 / 班级 / 困难学生标识筛出候选学生
     *
     * 返回 null 表示学生条件为空，不做学生维度限制。
     * ========================================================
     */
    private List<Long> resolveContestStudentIds(
            String keyword,
            Integer povertyStatus
    ) {

        boolean hasKeyword =
                hasText(keyword);

        if (
                !hasKeyword
                        &&
                        povertyStatus == null
        ) {

            return null;
        }


        LambdaQueryWrapper<SysUser>
                userWrapper =
                new LambdaQueryWrapper<>();


        if (
                hasKeyword
        ) {

            String kw =
                    keyword.trim();

            userWrapper.and(
                    w -> w.like(
                                    SysUser::getStudentNo,
                                    kw
                            )
                            .or()
                            .like(
                                    SysUser::getRealName,
                                    kw
                            )
                            .or()
                            .like(
                                    SysUser::getClassName,
                                    kw
                            )
            );
        }


        if (
                povertyStatus != null
        ) {

            userWrapper.eq(
                    SysUser::getPovertyStatus,
                    povertyStatus.shortValue()
            );
        }


        List<SysUser> users =
                sysUserMapper.selectList(
                        userWrapper
                );

        List<Long> ids =
                new ArrayList<>();


        if (
                users == null
        ) {

            return ids;
        }


        for (
                SysUser user :
                users
        ) {

            if (
                    user != null
                            &&
                            user.getId() != null
            ) {

                ids.add(
                        user.getId()
                );
            }
        }


        return ids;
    }


    /**
     * ========================================================
     * 批量预取学生信息，避免列表转换时的 N+1 查询
     * ========================================================
     */
    private Map<Long, SysUser> loadUsers(
            List<ScoreApply> applies
    ) {

        Map<Long, SysUser> userMap =
                new HashMap<>();


        if (
                applies == null
                        ||
                        applies.isEmpty()
        ) {

            return userMap;
        }


        List<Long> ids =
                new ArrayList<>();


        for (
                ScoreApply apply :
                applies
        ) {

            if (
                    apply != null
                            &&
                            apply.getStudentId() != null
                            &&
                            !ids.contains(
                                    apply.getStudentId()
                            )
            ) {

                ids.add(
                        apply.getStudentId()
                );
            }
        }


        if (
                ids.isEmpty()
        ) {

            return userMap;
        }


        List<SysUser> users =
                sysUserMapper.selectBatchIds(
                        ids
                );


        if (
                users == null
        ) {

            return userMap;
        }


        for (
                SysUser user :
                users
        ) {

            if (
                    user != null
                            &&
                            user.getId() != null
            ) {

                userMap.put(
                        user.getId(),
                        user
                );
            }
        }


        return userMap;
    }


    /**
     * 字符串是否有内容
     */
    private boolean hasText(
            String value
    ) {

        return value != null
                &&
                !value.trim().isEmpty();
    }


    /**
     * ========================================================
     * 初审待审核
     *
     * 干事 / 副部长 / 部长均可以审核
     * ========================================================
     */
    @GetMapping("/pending")
    public Result<Page<ScoreApplyVO>> pending(
            @RequestParam(
                    defaultValue = "1"
            )
            long pageNum,

            @RequestParam(
                    defaultValue = "10"
            )
            long pageSize,

            @RequestParam(
                    required = false
            )
            String studentNo,

            @RequestParam(
                    required = false
            )
            String className,

            @RequestParam(
                    required = false
            )
            String awardCategory,

            @RequestParam(
                    required = false
            )
            String hasCertificate,

            @RequestParam(
                    required = false
            )
            String projectType,

            HttpServletRequest request
    ) {

        Long currentUserId;

        try {

            currentUserId =
                    getCurrentUserId(request);

        } catch (Exception e) {

            return Result.fail(
                    e.getMessage()
            );
        }

        /*
         * 必须是档案部干事 / 副部长 / 部长
         */
        if (
                !isArchiveDepartmentMember(
                        currentUserId
                )
        ) {

            return Result.fail(
                    "你没有档案部个人证书初审权限"
            );
        }

        /*
         * 只查询：
         *
         * 初审状态 = 0
         *
         * 不再使用旧 status 判断
         */
        LambdaQueryWrapper<ScoreApply>
                wrapper =
                new LambdaQueryWrapper<>();

        wrapper.eq(
                ScoreApply::getApplyType,
                "CERTIFICATE"
        );

        /*
         * 按申报板块隔离：证书 / 科研 / 大创 各自独立审核。
         * 不传 projectType 时不过滤（兼容旧调用）。
         */
        wrapper.eq(
                normalizeProjectType(projectType) != null,
                ScoreApply::getProjectType,
                normalizeProjectType(projectType)
        );

        wrapper.eq(
                ScoreApply::getPreliminaryStatus,
                (short) 0
        );

        wrapper.orderByDesc(
                ScoreApply::getCreateTime
        );

        Page<ScoreApply> page =
                new Page<>(
                        pageNum,
                        pageSize
                );

        Page<ScoreApply> applyPage =
                scoreApplyMapper.selectPage(
                        page,
                        wrapper
                );

        List<ScoreApplyVO> voList =
                new ArrayList<>();

        for (
                ScoreApply apply :
                applyPage.getRecords()
        ) {

            ScoreApplyVO vo =
                    convertToVO(
                            apply
                    );

            /*
             * 学生筛选
             */
            if (
                    studentNo != null
                            &&
                            !studentNo.isBlank()
            ) {

                if (
                        vo.getStudentNo() == null
                                ||
                                !vo.getStudentNo()
                                        .contains(studentNo)
                ) {

                    continue;
                }
            }

            /*
             * 班级筛选
             */
            if (
                    className != null
                            &&
                            !className.isBlank()
            ) {

                if (
                        vo.getClassName() == null
                                ||
                                !vo.getClassName()
                                        .contains(className)
                ) {

                    continue;
                }
            }

            /*
             * 获奖类别
             */
            if (
                    awardCategory != null
                            &&
                            !awardCategory.isBlank()
            ) {

                if (
                        !awardCategory.equals(
                                vo.getAwardCategory()
                        )
                ) {

                    continue;
                }
            }

            /*
             * 是否有凭证
             */
            if (
                    hasCertificate != null
                            &&
                            !hasCertificate.isBlank()
            ) {

                if (
                        !hasCertificate.equals(
                                vo.getHasCertificate()
                        )
                ) {

                    continue;
                }
            }

            voList.add(
                    vo
            );
        }

        Page<ScoreApplyVO> voPage =
                new Page<>(
                        pageNum,
                        pageSize,
                        voList.size()
                );

        voPage.setRecords(
                voList
        );

        return Result.success(
                voPage
        );
    }

    /**
     * ========================================================
     * 初审
     *
     * 干事 / 副部长 / 部长
     *
     * 通过时必须填写认定分值
     * ========================================================
     */
    @PostMapping("/preliminary-audit")
    public Result<Void> preliminaryAudit(
            @RequestBody AuditRequest request,
            HttpServletRequest httpRequest
    ) {

        Long reviewerId;

        try {

            reviewerId =
                    getCurrentUserId(
                            httpRequest
                    );

        } catch (Exception e) {

            return Result.fail(
                    e.getMessage()
            );
        }

        /*
         * 权限
         */
        if (
                !isArchiveDepartmentMember(
                        reviewerId
                )
        ) {

            return Result.fail(
                    "你没有档案部个人证书初审权限"
            );
        }

        /*
         * 参数
         */
        if (
                request == null
        ) {

            return Result.error(
                    "审核参数不能为空"
            );
        }

        if (
                request.getId() == null
        ) {

            return Result.error(
                    "申请ID不能为空"
            );
        }

        if (
                request.getStatus() == null
        ) {

            return Result.error(
                    "审核状态不能为空"
            );
        }

        if (
                request.getStatus() != 1
                        &&
                        request.getStatus() != 2
        ) {

            return Result.error(
                    "审核状态无效"
            );
        }

        ScoreApply apply =
                scoreApplyMapper.selectById(
                        request.getId()
                );

        if (
                apply == null
        ) {

            return Result.error(
                    "申请不存在"
            );
        }

        if (
                !"CERTIFICATE".equals(
                        apply.getApplyType()
                )
        ) {

            return Result.error(
                    "该申请不是个人证书申请"
            );
        }

        /*
         * 防止重复初审
         */
        if (
                !Short.valueOf((short) 0)
                        .equals(
                                apply.getPreliminaryStatus()
                        )
        ) {

            return Result.error(
                    "该申请已经完成初审，不能重复审核"
            );
        }

        /*
         * =====================================================
         * 初审通过
         * =====================================================
         */
        if (
                request.getStatus() == 1
        ) {

            /*
             * 必须填写分值
             */
            if (
                    request.getFinalScore() == null
            ) {

                return Result.error(
                        "初审通过时必须填写认定分值"
                );
            }

            /*
             * 分值必须 > 0
             */
            if (
                    request.getFinalScore()
                            .compareTo(
                                    BigDecimal.ZERO
                            ) <= 0
            ) {

                return Result.error(
                        "认定分值必须大于0"
                );
            }

            /*
             * 保存档案部认定分值
             */
            apply.setApplyScore(
                    request.getFinalScore()
            );

            /*
             * 初审通过
             */
            apply.setPreliminaryStatus(
                    (short) 1
            );

            /*
             * 进入终审
             */
            apply.setFinalStatus(
                    (short) 0
            );

            /*
             * 旧总状态暂时保持待审核
             */
            apply.setStatus(
                    (short) 0
            );

        } else {

            /*
             * =================================================
             * 初审驳回
             * =================================================
             */

            apply.setApplyScore(
                    null
            );

            apply.setPreliminaryStatus(
                    (short) 2
            );

            /*
             * 驳回以后无需终审
             */
            apply.setFinalStatus(
                    (short) 2
            );

            apply.setStatus(
                    (short) 2
            );
        }

        apply.setPreliminaryReviewerId(
                reviewerId
        );

        apply.setPreliminaryReviewTime(
                LocalDateTime.now()
        );

        apply.setUpdateTime(
                LocalDateTime.now()
        );

        int result =
                scoreApplyMapper.updateById(
                        apply
                );

        if (
                result <= 0
        ) {

            return Result.error(
                    "初审操作失败"
            );
        }

        /*
         * 初审结果通知学生
         */
        sendCertificateNotice(
                apply,
                request.getStatus() == 1,
                "初审",
                reviewerId
        );

        return Result.success(
                null
        );
    }

    /**
     * ========================================================
     * 批量初审通过
     *
     * 权限：档案部干事 / 副部长 / 部长
     *
     * 每份证书的认定分值可能不同，必须逐条提交，
     * 后端逐条独立事务处理，任一失败不影响其它成功记录。
     * ========================================================
     */
    @PostMapping("/preliminary-audit/batch")
    public Result<BatchAuditResultVO> preliminaryAuditBatch(
            @RequestBody BatchPreliminaryAuditDTO request,
            HttpServletRequest httpRequest
    ) {

        Long reviewerId;

        try {

            reviewerId =
                    getCurrentUserId(
                            httpRequest
                    );

        } catch (Exception e) {

            return Result.fail(
                    e.getMessage()
            );
        }

        /*
         * 权限：与单条初审完全一致
         */
        if (
                !isArchiveDepartmentMember(
                        reviewerId
                )
        ) {

            return Result.fail(
                    "你没有档案部个人证书初审权限"
            );
        }

        if (
                request == null
                        || request.getItems() == null
                        || request.getItems().isEmpty()
        ) {

            return Result.error(
                    "请选择需要初审的证书申请"
            );
        }

        BatchAuditResultVO batchResult =
                certificateBatchAuditService
                        .batchPreliminary(
                                request.getItems(),
                                reviewerId
                        );

        /*
         * 批量初审通过结果通知学生
         */
        for (BatchPreliminaryAuditDTO.Item item
                : request.getItems()) {

            if (item == null || item.getId() == null) {

                continue;
            }

            ScoreApply apply =
                    scoreApplyMapper.selectById(
                            item.getId()
                    );

            if (apply != null
                    && Short.valueOf((short) 1)
                    .equals(
                            apply.getPreliminaryStatus()
                    )) {

                sendCertificateNotice(
                        apply,
                        true,
                        "初审",
                        reviewerId
                );
            }
        }

        return Result.success(
                batchResult
        );
    }

    /**
     * ========================================================
     * 终审待审核
     *
     * 只有档案部副部长 / 部长可以查看
     * ========================================================
     */
    @GetMapping("/final-pending")
    public Result<Page<ScoreApplyVO>> finalPending(
            @RequestParam(
                    defaultValue = "1"
            )
            long pageNum,

            @RequestParam(
                    defaultValue = "10"
            )
            long pageSize,

            @RequestParam(
                    required = false
            )
            String projectType,

            HttpServletRequest request
    ) {

        Long currentUserId;

        try {

            currentUserId =
                    getCurrentUserId(request);

        } catch (Exception e) {

            return Result.fail(
                    e.getMessage()
            );
        }

        /*
         * 只有副部长 / 部长
         */
        if (
                !isArchiveFinalReviewer(
                        currentUserId
                )
        ) {

            return Result.fail(
                    "只有档案部副部长、部长可以进行终审"
            );
        }

        LambdaQueryWrapper<ScoreApply>
                wrapper =
                new LambdaQueryWrapper<>();

        wrapper.eq(
                ScoreApply::getApplyType,
                "CERTIFICATE"
        );

        wrapper.eq(
                normalizeProjectType(projectType) != null,
                ScoreApply::getProjectType,
                normalizeProjectType(projectType)
        );

        /*
         * 初审通过
         */
        wrapper.eq(
                ScoreApply::getPreliminaryStatus,
                (short) 1
        );

        /*
         * 等待终审
         */
        wrapper.eq(
                ScoreApply::getFinalStatus,
                (short) 0
        );

        wrapper.orderByDesc(
                ScoreApply::getCreateTime
        );

        Page<ScoreApply> page =
                new Page<>(
                        pageNum,
                        pageSize
                );

        Page<ScoreApply> result =
                scoreApplyMapper.selectPage(
                        page,
                        wrapper
                );

        List<ScoreApplyVO> records =
                new ArrayList<>();

        for (
                ScoreApply apply :
                result.getRecords()
        ) {

            records.add(
                    convertToVO(apply)
            );
        }

        Page<ScoreApplyVO> voPage =
                new Page<>(
                        result.getCurrent(),
                        result.getSize(),
                        result.getTotal()
                );

        voPage.setRecords(
                records
        );

        return Result.success(
                voPage
        );
    }

    /**
     * ========================================================
     * 终审
     *
     * 只有副部长 / 部长
     *
     * 终审通过以后：
     *
     * ScoreRecord
     *       ↓
     * 正式成绩
     * ========================================================
     */
    @PostMapping("/final-audit")
    public Result<Void> finalAudit(
            @RequestBody AuditRequest request,
            HttpServletRequest httpRequest
    ) {

        Long reviewerId;

        try {

            reviewerId =
                    getCurrentUserId(
                            httpRequest
                    );

        } catch (Exception e) {

            return Result.fail(
                    e.getMessage()
            );
        }

        /*
         * =====================================================
         * 权限
         * =====================================================
         */

        if (
                !isArchiveFinalReviewer(
                        reviewerId
                )
        ) {

            return Result.fail(
                    "只有档案部副部长、部长可以进行终审"
            );
        }

        /*
         * =====================================================
         * 参数
         * =====================================================
         */

        if (
                request == null
        ) {

            return Result.error(
                    "审核参数不能为空"
            );
        }

        if (
                request.getId() == null
        ) {

            return Result.error(
                    "申请ID不能为空"
            );
        }

        if (
                request.getStatus() == null
        ) {

            return Result.error(
                    "审核状态不能为空"
            );
        }

        if (
                request.getStatus() != 1
                        &&
                        request.getStatus() != 2
        ) {

            return Result.error(
                    "审核状态无效"
            );
        }

        ScoreApply apply =
                scoreApplyMapper.selectById(
                        request.getId()
                );

        if (
                apply == null
        ) {

            return Result.error(
                    "申请不存在"
            );
        }

        if (
                !"CERTIFICATE".equals(
                        apply.getApplyType()
                )
        ) {

            return Result.error(
                    "该申请不是个人证书申请"
            );
        }

        /*
         * 必须通过初审
         */
        if (
                !Short.valueOf((short) 1)
                        .equals(
                                apply.getPreliminaryStatus()
                        )
        ) {

            return Result.error(
                    "该申请尚未通过初审，不能进行终审"
            );
        }

        /*
         * 防止重复终审
         */
        if (
                !Short.valueOf((short) 0)
                        .equals(
                                apply.getFinalStatus()
                        )
        ) {

            return Result.error(
                    "该申请已经完成终审，不能重复审核"
            );
        }

        /*
         * =====================================================
         * 终审驳回
         * =====================================================
         */

        if (
                request.getStatus() == 2
        ) {

            apply.setFinalStatus(
                    (short) 2
            );

            apply.setStatus(
                    (short) 2
            );

            apply.setFinalReviewerId(
                    reviewerId
            );

            apply.setFinalReviewTime(
                    LocalDateTime.now()
            );

            apply.setUpdateTime(
                    LocalDateTime.now()
            );

            scoreApplyMapper.updateById(
                    apply
            );

            /*
             * 终审驳回通知学生
             */
            sendCertificateNotice(
                    apply,
                    false,
                    "终审",
                    reviewerId
            );

            return Result.success(
                    null
            );
        }

        /*
         * =====================================================
         * 终审通过
         *
         * 副部长 / 部长可以在终审时直接修改认定分值：
         * request.finalScore 非空则以它为准，
         * 为空则沿用初审写入的分值。
         * =====================================================
         */

        BigDecimal effectiveScore =
                request.getFinalScore() != null
                        ? request.getFinalScore()
                        : apply.getApplyScore();


        if (
                effectiveScore == null
        ) {

            return Result.error(
                    "该申请没有档案部认定分值，无法终审"
            );
        }


        if (
                effectiveScore
                        .compareTo(
                                BigDecimal.ZERO
                        ) <= 0
        ) {

            return Result.error(
                    "档案部认定分值必须大于0"
            );
        }

        /*
         * =====================================================
         * 终审通过
         *
         * 正式成绩生成已下沉到 Service，
         * 在同一个事务内完成：
         * 学期校验 + 重复守卫 + ScoreRecord + ScoreFlow + 申请状态。
         * =====================================================
         */

        try {

            String message =
                    certificateScoreFinalizeService
                            .finalizeApproval(
                                    apply,
                                    reviewerId,
                                    request.getFinalScore()
                            );

            if (message != null) {

                return Result.error(
                        message
                );
            }

            /*
             * 终审通过通知学生（以库里最新分值 / 状态为准）
             */
            ScoreApply settled =
                    scoreApplyMapper.selectById(
                            apply.getId()
                    );

            sendCertificateNotice(
                    settled == null ? apply : settled,
                    true,
                    "终审",
                    reviewerId
            );

            return Result.success(
                    null
            );

        } catch (DuplicateKeyException e) {

            /*
             * 并发场景：
             *
             * 另一个请求已经为同一申请生成成绩记录，
             * 唯一索引 uk_score_record_source 拦截了重复写入，
             * 事务整体回滚，这里做幂等提示。
             */
            return Result.error(
                    "该证书已经生成正式成绩记录，不能重复审批"
            );
        }
    }

    /**
     * ========================================================
     * 批量终审通过
     *
     * 权限：档案部副部长 / 部长
     *
     * 逐条复用 CertificateScoreFinalizeService.finalizeApproval，
     * 在同一事务内生成正式成绩；并发重复由唯一索引兜底，
     * 单条冲突不影响整批其它记录。
     * ========================================================
     */
    @PostMapping("/final-audit/batch")
    public Result<BatchAuditResultVO> finalAuditBatch(
            @RequestBody BatchFinalAuditDTO request,
            HttpServletRequest httpRequest
    ) {

        Long reviewerId;

        try {

            reviewerId =
                    getCurrentUserId(
                            httpRequest
                    );

        } catch (Exception e) {

            return Result.fail(
                    e.getMessage()
            );
        }

        /*
         * 权限：与单条终审完全一致
         */
        if (
                !isArchiveFinalReviewer(
                        reviewerId
                )
        ) {

            return Result.fail(
                    "只有档案部副部长、部长可以进行终审"
            );
        }

        if (
                request == null
                        || request.getIds() == null
                        || request.getIds().isEmpty()
        ) {

            return Result.error(
                    "请选择需要终审的证书申请"
            );
        }

        BatchAuditResultVO batchResult =
                certificateBatchAuditService
                        .batchFinal(
                                request.getIds(),
                                reviewerId
                        );

        /*
         * 批量终审通过结果通知学生
         */
        for (Long applyId : request.getIds()) {

            if (applyId == null) {

                continue;
            }

            ScoreApply apply =
                    scoreApplyMapper.selectById(
                            applyId
                    );

            if (apply != null
                    && Short.valueOf((short) 1)
                    .equals(
                            apply.getFinalStatus()
                    )) {

                sendCertificateNotice(
                        apply,
                        true,
                        "终审",
                        reviewerId
                );
            }
        }

        return Result.success(
                batchResult
        );
    }

    /**
     * ========================================================
     * Entity → VO
     * ========================================================
     */
    private ScoreApplyVO convertToVO(
            ScoreApply apply
    ) {

        return convertToVO(
                apply,
                null
        );
    }

    /**
     * ========================================================
     * Entity → VO（可传入已批量预取的学员 Map，避免 N+1）
     * ========================================================
     */
    private ScoreApplyVO convertToVO(
            ScoreApply apply,
            Map<Long, SysUser> userMap
    ) {

        ScoreApplyVO vo =
                new ScoreApplyVO();

        vo.setId(
                apply.getId()
        );

        vo.setStudentId(
                apply.getStudentId()
        );

        vo.setApplyType(
                apply.getApplyType()
        );

        vo.setProjectType(
                apply.getProjectType()
        );

        /*
         * 档案部认定分值
         *
         * 学生提交时为 null
         * 初审通过以后才有值
         */
        vo.setApplyScore(
                apply.getApplyScore()
        );

        vo.setScore(
                apply.getApplyScore()
        );

        /*
         * =====================================================
         * 总状态
         * =====================================================
         */

        vo.setStatus(
                apply.getStatus() != null
                        ? apply.getStatus().intValue()
                        : 0
        );

        /*
         * =====================================================
         * 初审状态
         * =====================================================
         */

        vo.setPreliminaryStatus(
                apply.getPreliminaryStatus() != null
                        ? apply.getPreliminaryStatus().intValue()
                        : 0
        );

        vo.setPreliminaryReviewerId(
                apply.getPreliminaryReviewerId()
        );

        vo.setPreliminaryReviewTime(
                apply.getPreliminaryReviewTime()
        );

        /*
         * =====================================================
         * 终审状态
         * =====================================================
         */

        vo.setFinalStatus(
                apply.getFinalStatus() != null
                        ? apply.getFinalStatus().intValue()
                        : 0
        );

        vo.setFinalReviewerId(
                apply.getFinalReviewerId()
        );

        vo.setFinalReviewTime(
                apply.getFinalReviewTime()
        );

        /*
         * =====================================================
         * 材料
         * =====================================================
         */

        vo.setMaterialFile(
                apply.getMaterialFile()
        );

        /*
         * =====================================================
         * 创建时间
         * =====================================================
         */

        vo.setCreateTime(
                apply.getCreateTime()
        );

        /*
         * =====================================================
         * 学生信息
         * =====================================================
         */

        if (
                apply.getStudentId() != null
        ) {

            SysUser user =
                    userMap != null
                            ? userMap.get(
                                    apply.getStudentId()
                            )
                            : sysUserMapper.selectById(
                                    apply.getStudentId()
                            );

            if (
                    user != null
            ) {

                /*
                 * 学号
                 */
                vo.setStudentNo(
                        user.getStudentNo()
                );

                /*
                 * 班级
                 */
                vo.setClassName(
                        ClassNameUtils.normalize(
                                user.getClassName()
                        )
                );

                /*
                 * 学生姓名
                 */
                vo.setStudentName(
                        user.getRealName()
                );

                /*
                 * 困难学生标识
                 */
                vo.setPovertyStatus(
                        user.getPovertyStatus() != null
                                ? user.getPovertyStatus().intValue()
                                : 0
                );
            }
        }

        /*
         * =====================================================
         * 个人证书
         * =====================================================
         */

        if (
                "CERTIFICATE".equals(
                        apply.getApplyType()
                )
        ) {

            parseCertificateDescription(
                    apply.getDescription(),
                    vo
            );

            /*
             * 页面标题
             */
            if (
                    vo.getAwardName() != null
                            &&
                            !vo.getAwardName().isBlank()
            ) {

                vo.setTitle(
                        vo.getAwardName()
                );

            } else {

                vo.setTitle(
                        "个人证书申报"
                );
            }
        }

        /*
         * =====================================================
         * 规则
         * =====================================================
         */

        if (
                apply.getRuleId() != null
        ) {

            ScoreRule rule =
                    scoreRuleMapper.selectById(
                            apply.getRuleId()
                    );

            if (
                    rule != null
            ) {

                vo.setRuleName(
                        rule.getName()
                );
            }
        }

        return vo;
    }

    /**
     * ========================================================
     * 解析个人证书JSON
     * ========================================================
     */
    private void parseCertificateDescription(
            String description,
            ScoreApplyVO vo
    ) {

        if (
                description == null
                        || description.isBlank()
        ) {

            return;
        }

        try {

            JsonNode node =
                    objectMapper.readTree(
                            description
                    );

            vo.setAwardCategory(
                    getText(
                            node,
                            "awardCategory"
                    )
            );

            vo.setAwardName(
                    getText(
                            node,
                            "awardName"
                    )
            );

            vo.setAwardLevel(
                    getText(
                            node,
                            "awardLevel"
                    )
            );

            vo.setAwardGrade(
                    getText(
                            node,
                            "awardGrade"
                    )
            );

            vo.setAwardGradeOther(
                    getText(
                            node,
                            "awardGradeOther"
                    )
            );

            vo.setAwardTime(
                    getText(
                            node,
                            "awardTime"
                    )
            );

            vo.setAwardType(
                    getText(
                            node,
                            "awardType"
                    )
            );

            vo.setHasCertificate(
                    getText(
                            node,
                            "hasCertificate"
                    )
            );

            vo.setCertificateReason(
                    getText(
                            node,
                            "certificateReason"
                    )
            );

            vo.setDescription(
                    getText(
                            node,
                            "description"
                    )
            );

        } catch (
                Exception e
        ) {

            vo.setDescription(
                    description
            );
        }
    }

    /**
     * ========================================================
     * JSON字段读取
     * ========================================================
     */
    /**
     * 申报板块参数归一化
     *
     * 不传时返回 null，表示不按板块过滤（兼容旧调用）；
     * 传入时只接受 AWARD / RESEARCH / INNOVATION。
     */
    private String normalizeProjectType(
            String projectType
    ) {

        if (projectType == null || projectType.isBlank()) {
            return null;
        }

        String value = projectType.trim().toUpperCase();

        if ("RESEARCH".equals(value)
                || "INNOVATION".equals(value)
                || "AWARD".equals(value)) {

            return value;
        }

        return null;
    }

    private String getText(
            JsonNode node,
            String field
    ) {

        if (
                node == null
                        ||
                        !node.has(field)
                        ||
                        node.get(field).isNull()
        ) {

            return null;
        }

        return node.get(field)
                .asText();
    }

    /**
     * ========================================================
     * 审核请求
     * ========================================================
     */
    public static class AuditRequest {

        private Long id;

        private Integer status;

        private BigDecimal finalScore;

        public Long getId() {

            return id;
        }

        public void setId(
                Long id
        ) {

            this.id = id;
        }

        public Integer getStatus() {

            return status;
        }

        public void setStatus(
                Integer status
        ) {

            this.status = status;
        }

        public BigDecimal getFinalScore() {

            return finalScore;
        }

        public void setFinalScore(
                BigDecimal finalScore
        ) {

            this.finalScore = finalScore;
        }
    }

    /**
     * ========================================================
     * 个人证书存储结构
     * ========================================================
     */
    private static class CertificateDescription {

        public String awardCategory;

        public String awardName;

        public String awardLevel;

        public String awardGrade;

        public String awardGradeOther;

        public String awardTime;

        public String awardType;

        public String hasCertificate;

        public String certificateReason;

        public String description;
    }
}