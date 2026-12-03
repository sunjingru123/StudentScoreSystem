package com.student.studentscoresystem;

import com.student.studentscoresystem.entity.SysUser;
import com.student.studentscoresystem.mapper.SysUserMapper;
import com.student.studentscoresystem.service.PovertyCenterPermissionService;
import com.student.studentscoresystem.service.ScoreManagerPermissionService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 贫困生管理权限测试。
 *
 * 只有「辅导员端账号 + 姓名命中配置」才可以用，
 * 学生在内的其它人一律不可见。
 */
class PovertyCenterPermissionServiceTest {

    private static final Long USER_ID = 500L;

    private PovertyCenterPermissionService service(
            boolean counselor,
            boolean senior,
            String realName
    ) {

        SysUserMapper sysUserMapper = mock(SysUserMapper.class);

        ScoreManagerPermissionService scorePermission =
                mock(ScoreManagerPermissionService.class);

        when(scorePermission.isCounselor(USER_ID)).thenReturn(counselor);
        when(scorePermission.isSeniorCounselor(USER_ID)).thenReturn(senior);

        SysUser user = new SysUser();
        user.setId(USER_ID);
        user.setRealName(realName);

        when(sysUserMapper.selectById(USER_ID)).thenReturn(user);

        return new PovertyCenterPermissionService(
                sysUserMapper,
                scorePermission,
                "邹,测试辅导员"
        );
    }

    @Test
    void counselorNamedZouCanManage() {

        assertTrue(service(true, false, "邹老师").canManagePoverty(USER_ID));
    }

    @Test
    void seniorCounselorNamedZouCanManage() {

        assertTrue(service(false, true, "邹某某").canManagePoverty(USER_ID));
    }

    @Test
    void otherCounselorCannotManage() {

        assertFalse(service(true, false, "李老师").canManagePoverty(USER_ID));
    }

    @Test
    void studentCannotManage() {

        assertFalse(service(false, false, "邹同学").canManagePoverty(USER_ID));
    }

    @Test
    void nullUserCannotManage() {

        assertFalse(service(true, false, "邹老师").canManagePoverty(null));
    }

    @Test
    void adminHasSamePovertyFeaturesAsCounselor() {
        ScoreManagerPermissionService scorePermission = mock(ScoreManagerPermissionService.class);
        when(scorePermission.isAdmin(USER_ID)).thenReturn(true);
        PovertyCenterPermissionService service = new PovertyCenterPermissionService(
                mock(SysUserMapper.class), scorePermission, "邹");

        /* 管理员与邹老师功能完全一致：名单、活动、获奖、成绩都能用 */
        assertTrue(service.canManageGrades(USER_ID));
        assertTrue(service.canManagePoverty(USER_ID));
        service.requireManager(USER_ID);
        service.requireGradeManager(USER_ID);
    }

    @Test
    void gradesKeepExistingCounselorRestrictions() {
        assertTrue(service(true, false, "邹老师").canManageGrades(USER_ID));
        assertThrows(SecurityException.class,
                () -> service(true, false, "李老师").requireGradeManager(USER_ID));
        assertThrows(SecurityException.class,
                () -> service(false, false, "邹同学").requireGradeManager(USER_ID));
    }

    @Test
    void requireManagerThrowsForOthers() {

        PovertyCenterPermissionService service =
                service(true, false, "李老师");

        assertThrows(
                SecurityException.class,
                () -> service.requireManager(USER_ID)
        );
    }
}
