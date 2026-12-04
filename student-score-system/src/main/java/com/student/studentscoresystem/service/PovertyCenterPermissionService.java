package com.student.studentscoresystem.service;

import com.student.studentscoresystem.entity.SysUser;
import com.student.studentscoresystem.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * =========================================================
 * 贫困生管理权限判定（仅指定辅导员可见）
 * =========================================================
 *
 * 判定依据：
 *
 * 1. 系统管理员（与辅导员端功能完全一致）；
 * 2. 辅导员端账号（辅导员 / 高级辅导员 / 教师）且姓名命中配置的允许名单
 *    （application.yml: app.poverty.manager-names，默认「邹」）。
 *
 * 说明：
 *
 * 1. 不新增角色、不修改现有角色体系；
 * 2. 其它人（含部门成员、学生）一律不可见、不可调用；
 * 3. 前端只依据本判定控制菜单与页面，
 *    真正的拦截始终由后端接口完成。
 * =========================================================
 */
@Component
public class PovertyCenterPermissionService {

    private final SysUserMapper sysUserMapper;

    private final ScoreManagerPermissionService scoreManagerPermissionService;

    /**
     * 允许使用贫困生管理功能的辅导员姓名关键字
     *
     * 多个用英文逗号分隔。
     */
    private final List<String> allowedNameKeywords;

    public PovertyCenterPermissionService(
            SysUserMapper sysUserMapper,
            ScoreManagerPermissionService scoreManagerPermissionService,
            @Value("${app.poverty.manager-names:邹}")
            String allowedNames
    ) {

        this.sysUserMapper = sysUserMapper;

        this.scoreManagerPermissionService = scoreManagerPermissionService;

        this.allowedNameKeywords = parseNames(allowedNames);
    }

    /**
     * 当前用户是否可以使用贫困生管理
     */
    public boolean canManagePoverty(Long userId) {

        if (userId == null) {

            return false;
        }

        /* 管理员与指定辅导员拥有完全相同的功能 */
        if (scoreManagerPermissionService.isAdmin(userId)) {

            return true;
        }

        if (!scoreManagerPermissionService.isCounselor(userId)
                && !scoreManagerPermissionService.isSeniorCounselor(userId)) {

            return false;
        }

        SysUser user = sysUserMapper.selectById(userId);

        if (user == null || user.getRealName() == null) {

            return false;
        }

        String realName = user.getRealName().trim();

        for (String keyword : allowedNameKeywords) {

            if (!keyword.isEmpty() && realName.contains(keyword)) {

                return true;
            }
        }

        return false;
    }

    /**
     * 校验权限，无权限时抛出业务异常
     */
    public void requireManager(Long userId) {

        if (userId == null) {

            throw new IllegalArgumentException("请先登录");
        }

        if (!canManagePoverty(userId)) {

            throw new SecurityException(
                    "只有管理员或负责贫困生管理的辅导员可以操作"
            );
        }
    }

    public boolean canManageGrades(Long userId) {

        /* 成绩管理已经包含在 canManagePoverty 里，保留兼容旧调用 */
        return canManagePoverty(userId);
    }

    /**
     * 是否可以删除整个学期的成绩（仅管理员）
     *
     * 删除学期成绩属于高危操作，只开放给系统管理员。
     */
    public boolean canDeleteGrades(Long userId) {

        return userId != null
                && scoreManagerPermissionService.isAdmin(userId);
    }

    public void requireGradeDeleter(Long userId) {

        if (userId == null) {

            throw new IllegalArgumentException("请先登录");
        }

        if (!canDeleteGrades(userId)) {

            throw new SecurityException("只有管理员可以删除整个学期的成绩");
        }
    }

    public void requireGradeManager(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录");
        }
        if (!canManageGrades(userId)) {
            throw new SecurityException("只有管理员或负责贫困生管理的辅导员可以操作成绩");
        }
    }

    private List<String> parseNames(String raw) {

        List<String> names = new ArrayList<>();

        if (raw == null || raw.isBlank()) {

            return names;
        }

        for (String part : raw.split(",")) {

            String name = part.trim();

            if (!name.isEmpty()) {

                names.add(name);
            }
        }

        return names;
    }
}
