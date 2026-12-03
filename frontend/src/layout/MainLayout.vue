<template>

  <el-container class="layout">


    <!-- =====================================================
         左侧菜单
    ====================================================== -->

    <el-aside
      width="230px"
      class="aside"
    >

      <!-- Logo -->

      <div class="logo">

        <div class="logo-icon">
          🎓
        </div>

        <div class="logo-title">
          学生综合测评系统
        </div>

        <div class="logo-subtitle">
          学生端
        </div>

      </div>


      <!-- =================================================
           菜单
      ================================================= -->

      <el-menu
        :default-active="route.path"
        router
        class="menu"
      >


        <!-- 首页 -->

        <el-menu-item
          index="/home"
        >

          <el-icon>
            <House />
          </el-icon>

          <span>
            首页
          </span>

        </el-menu-item>


        <!-- 我的成绩 -->

        <el-menu-item
          index="/home/score"
        >

          <el-icon>
            <Trophy />
          </el-icon>

          <span>
            我的成绩
          </span>

        </el-menu-item>


        <!-- 个人加分申请 -->

        <el-menu-item
          index="/home/apply"
        >

          <el-icon>
            <DocumentAdd />
          </el-icon>

          <span>
            个人证书申报
          </span>

        </el-menu-item>


        <!-- 我的申请 -->

        <el-menu-item
          index="/home/record"
        >

          <el-icon>
            <Document />
          </el-icon>

          <span>
            我的申请记录
          </span>

        </el-menu-item>


        <!-- 科研申报 -->

        <el-menu-item
          index="/home/research-apply"
        >

          <el-icon>
            <DataAnalysis />
          </el-icon>

          <span>
            科研申报
          </span>

        </el-menu-item>


        <!-- 大创项目申报 -->

        <el-menu-item
          index="/home/innovation-apply"
        >

          <el-icon>
            <EditPen />
          </el-icon>

          <span>
            大创项目申报
          </span>

        </el-menu-item>





        <!--
 ★ 档案部个人证书审核
 ★ 干事 / 副部长 / 部长均可审核
-->

        <el-menu-item
          v-if="archiveLeader"
          index="/home/certificate-audit"
        >

          <el-icon>
            <FolderChecked />
          </el-icon>

          <span>
            个人证书审核
          </span>

        </el-menu-item>


        <!-- 科研申报审核（档案部） -->

        <el-menu-item
          v-if="archiveLeader"
          index="/home/research-audit"
        >

          <el-icon>
            <DataAnalysis />
          </el-icon>

          <span>
            科研申报审核
          </span>

        </el-menu-item>


        <!-- 大创项目审核（档案部） -->

        <el-menu-item
          v-if="archiveLeader"
          index="/home/innovation-audit"
        >

          <el-icon>
            <EditPen />
          </el-icon>

          <span>
            大创项目审核
          </span>

        </el-menu-item>


        <!--
 ★ 档案部部门加减分申报审核
 ★ 仅部长 / 副部长
-->

        <el-menu-item
          v-if="archiveApplyAudit"
          index="/home/archive-department-audit"
        >

          <el-icon>
            <Checked />
          </el-icon>

          <span>
            部门申报审核
          </span>

        </el-menu-item>





        <!--
 ★ 档案部学生成绩管理
 ★ 仅部长 / 副部长
-->

        <el-menu-item
          v-if="archiveScoreManager"
          index="/home/student-scores"
        >

          <el-icon>
            <DataAnalysis />
          </el-icon>

          <span>
            学生成绩管理
          </span>

        </el-menu-item>


        <!--
 ★ 困难学生名单导入
 ★ 档案部部长
-->

        <el-menu-item
          v-if="povertyImporter"
          index="/home/poverty-import"
        >

          <el-icon>
            <Upload />
          </el-icon>

          <span>
            困难学生名单导入
          </span>

        </el-menu-item>


        <!-- =================================================
             消息
        ================================================== -->

        <el-menu-item
          index="/home/message"
        >

          <el-icon>
            <Bell />
          </el-icon>

          <span>
            消息通知
          </span>

        </el-menu-item>


      </el-menu>

    </el-aside>


    <!-- =====================================================
         移动端抽屉菜单
    ====================================================== -->

    <el-drawer
      v-model="mobileMenuVisible"
      direction="ltr"
      size="280px"
      :with-header="false"
      class="mobile-drawer"
    >

      <div class="mobile-drawer-logo">
        <div class="mobile-drawer-logo-icon">🎓</div>
        <div class="mobile-drawer-logo-title">学生综合测评系统</div>
        <div class="mobile-drawer-logo-subtitle">学生端</div>
      </div>

      <el-menu
        :default-active="route.path"
        router
        class="menu mobile-drawer-menu"
        @select="closeMobileMenu"
      >

        <el-menu-item index="/home">
          <el-icon><House /></el-icon>
          <span>首页</span>
        </el-menu-item>

        <el-menu-item index="/home/score">
          <el-icon><Trophy /></el-icon>
          <span>我的成绩</span>
        </el-menu-item>

        <el-menu-item index="/home/apply">
          <el-icon><DocumentAdd /></el-icon>
          <span>个人证书申报</span>
        </el-menu-item>

        <el-menu-item index="/home/record">
          <el-icon><Document /></el-icon>
          <span>我的申请记录</span>
        </el-menu-item>

        <el-menu-item index="/home/research-apply">
          <el-icon><DataAnalysis /></el-icon>
          <span>科研申报</span>
        </el-menu-item>

        <el-menu-item index="/home/innovation-apply">
          <el-icon><EditPen /></el-icon>
          <span>大创项目申报</span>
        </el-menu-item>

        <el-menu-item
          v-if="archiveLeader"
          index="/home/certificate-audit"
        >
          <el-icon><FolderChecked /></el-icon>
          <span>个人证书审核</span>
        </el-menu-item>

        <el-menu-item
          v-if="archiveLeader"
          index="/home/research-audit"
        >
          <el-icon><DataAnalysis /></el-icon>
          <span>科研申报审核</span>
        </el-menu-item>

        <el-menu-item
          v-if="archiveLeader"
          index="/home/innovation-audit"
        >
          <el-icon><EditPen /></el-icon>
          <span>大创项目审核</span>
        </el-menu-item>

        <el-menu-item
          v-if="archiveApplyAudit"
          index="/home/archive-department-audit"
        >
          <el-icon><Checked /></el-icon>
          <span>部门申报审核</span>
        </el-menu-item>

        <el-menu-item
          v-if="archiveScoreManager"
          index="/home/student-scores"
        >
          <el-icon><DataAnalysis /></el-icon>
          <span>学生成绩管理</span>
        </el-menu-item>

        <el-menu-item
          v-if="povertyImporter"
          index="/home/poverty-import"
        >
          <el-icon><Upload /></el-icon>
          <span>困难学生名单导入</span>
        </el-menu-item>

        <el-menu-item index="/home/message">
          <el-icon><Bell /></el-icon>
          <span>消息通知</span>
        </el-menu-item>

      </el-menu>

    </el-drawer>

    <!-- =====================================================
         右侧
    ====================================================== -->

    <el-container>


      <!-- 顶部 -->

      <el-header class="header">


        <div class="header-left">

          <el-button
            class="mobile-menu-button"
            circle
            @click="mobileMenuVisible = true"
            aria-label="打开菜单"
          >
            <el-icon><Menu /></el-icon>
          </el-button>

          <span class="system-name">
            学生综合测评系统
          </span>

          <span class="system-role">
            学生端
          </span>

        </div>


        <div class="header-right">


          <div class="user-info">

            <el-avatar
              :size="38"
            >

              {{ userName.charAt(0) }}

            </el-avatar>


            <div class="user-text">

              <span class="welcome">
                欢迎
              </span>

              <span class="user-name">
                {{ userName }}
              </span>

            </div>

          </div>


          <el-button
            type="primary"
            plain
            @click="goChangePassword"
          >

            <el-icon>
              <Lock />
            </el-icon>

            修改密码

          </el-button>


          <el-button
            type="danger"
            plain
            @click="logout"
          >

            <el-icon>
              <SwitchButton />
            </el-icon>

            退出登录

          </el-button>


        </div>


      </el-header>


      <!-- =================================================
           页面主体
      ================================================== -->

      <el-main class="main">

        <router-view />

      </el-main>


    </el-container>


  </el-container>

</template>


<script setup>

import {
  ref,
  onMounted
} from 'vue'


import {
  useRouter,
  useRoute
} from 'vue-router'


import {
  ElMessage
} from 'element-plus'


import {
  House,
  Trophy,
  DocumentAdd,
  Document,
  EditPen,
  Checked,
  FolderChecked,
  DataAnalysis,
  Download,
  Upload,
  Bell,
  SwitchButton,
  Lock,
  Menu
} from '@element-plus/icons-vue'


import request from '@/utils/request'


const router =
  useRouter()


const route =
  useRoute()


// =========================================================
// 用户
// =========================================================

const userName =
  ref('学生')


const departmentLeader =
  ref(false)


const archiveLeader =
  ref(false)


// 档案部部长 / 副部长：可查看全部学生成绩并删除加减分
const archiveScoreManager =
  ref(false)


// 档案部部长 / 副部长：审核部门加减分申报
const archiveApplyAudit =
  ref(false)


// 档案部部长：导入困难学生名单
const povertyImporter =
  ref(false)


// =========================================================
// 获取当前用户
// =========================================================

function loadUser() {

  const userStr =
    localStorage.getItem('user')


  if (!userStr) {

    router.replace('/login')

    return

  }


  try {

    const user =
      JSON.parse(userStr)




    userName.value =
      user.realName ||
      user.username ||
      '学生'


  } catch (error) {

    console.error(
      '读取用户信息失败：',
      error
    )

  }

}


// =========================================================
// 查询部门身份
//
// 这里不要直接相信 localStorage。
// 最终以数据库权限为准。
// =========================================================

async function loadPermission() {

  try {

    const res =
      await request.get(
        '/departmentScoreApply/my-permissions'
      )





    /*
     * request.js 已经返回 response.data
     */

    if (
      !res ||
      (Number(res.code) !== 200 &&
        Number(res.code) !== 0)
    ) {

      departmentLeader.value = false

      archiveLeader.value = false

      archiveScoreManager.value = false

      archiveApplyAudit.value = false

      povertyImporter.value = false

      return

    }


    const data =
      res.data || {}


    /*
     * 部门审核权限：
     *
     * 只有副部长 / 部长
     */

    departmentLeader.value =
      data.canDepartmentAudit === true ||
      Number(data.canDepartmentAudit) === 1


    /*
 * 档案部证书审核人员：
 *
 * 档案部干事 / 副部长 / 部长
 */

    archiveLeader.value =

      Array.isArray(data.departments) &&

      data.departments.some(
        department =>

          department.departmentName === '档案部' &&

          (
            department.position === '干事' ||
            department.position === '副部长' ||
            department.position === '部长'
          )
      )


    /*
     * 档案部成绩管理：
     *
     * 仅限部长 / 副部长（干事不能维护学生成绩）
     */

    archiveScoreManager.value =

      Array.isArray(data.departments) &&

      data.departments.some(
        department =>

          department.departmentName === '档案部' &&

          (
            department.position === '副部长' ||
            department.position === '部长'
          )
      )


    /*
     * 档案部部门申报审核：
     *
     * 以后端返回的 canArchiveAudit 为准
     */

    archiveApplyAudit.value =
      data.canArchiveAudit === true ||
      Number(data.canArchiveAudit) === 1


    /*
     * 困难学生名单导入：
     *
     * 档案部部长，
     * 以后端返回的 canImportPoverty 为准
     */

    povertyImporter.value =
      data.canImportPoverty === true ||
      Number(data.canImportPoverty) === 1




  }
  catch (error) {

    console.error(
      '获取部门权限失败：',
      error
    )

    departmentLeader.value = false

    archiveLeader.value = false

    archiveScoreManager.value = false

    archiveApplyAudit.value = false

    povertyImporter.value = false

  }

}

// =========================================================
// 退出登录
// =========================================================

const mobileMenuVisible = ref(false)

function closeMobileMenu() {
  mobileMenuVisible.value = false
}

function goChangePassword() {

  router.push(
    '/change-password'
  )

}


// =========================================================
// 退出登录
// =========================================================

function logout() {

  /*
   * 通知后端清空会话，
   * 使当前 Token 立即失效（同一账号只允许一处登录）。
   * 失败也不阻断本地退出。
   */
  try {

    request.post(
      '/login/logout'
    ).catch(() => {})

  } catch (error) {

    // 忽略
  }


  localStorage.removeItem(
    'token'
  )


  localStorage.removeItem(
    'user'
  )


  router.replace(
    '/login'
  )

}


// =========================================================
// 初始化
// =========================================================

onMounted(async () => {

  loadUser()

  await loadPermission()

})

</script>


<style scoped>

.layout {

  height: 100vh;

  min-height: 600px;

  background:
    #f5f7fa;

}


/* =========================================================
   左侧
========================================================= */

.aside {

  background:
    #304156;

  color:
    white;

  overflow:
    hidden;

}


/* =========================================================
   Logo
========================================================= */

.logo {

  height:
    120px;

  display:
    flex;

  flex-direction:
    column;

  align-items:
    center;

  justify-content:
    center;

  border-bottom:
    1px solid
    rgba(255,255,255,.08);

}


.logo-icon {

  font-size:
    28px;

  margin-bottom:
    5px;

}


.logo-title {

  font-size:
    19px;

  font-weight:
    bold;

}


.logo-subtitle {

  margin-top:
    5px;

  font-size:
    13px;

  color:
    #aeb8c4;

}


/* =========================================================
   菜单
========================================================= */

.menu {

  border-right:
    none;

  padding-top:
    10px;

  background:
    transparent;

}


.menu :deep(.el-menu-item) {

  height:
    52px;

  line-height:
    52px;

  margin:
    4px 10px;

  border-radius:
    6px;

  color:
    #bfcbd9;

  font-size:
    15px;

}


.menu :deep(.el-menu-item:hover) {

  background:
    #263445;

}


.menu :deep(.el-menu-item.is-active) {

  background:
    #409eff;

  color:
    white;

}


.menu :deep(.el-icon) {

  font-size:
    18px;

  margin-right:
    10px;

}


/* =========================================================
   顶部
========================================================= */

.header {

  height:
    64px;

  padding:
    0 25px;

  background:
    white;

  border-bottom:
    1px solid
    #ebeef5;

  display:
    flex;

  align-items:
    center;

  justify-content:
    space-between;

}


.header-left {

  display:
    flex;

  align-items:
    center;

  gap:
    12px;

}


.system-name {

  font-size:
    20px;

  font-weight:
    bold;

  color:
    #303133;

}


.system-role {

  padding:
    4px 10px;

  font-size:
    12px;

  color:
    #409eff;

  background:
    #ecf5ff;

  border-radius:
    12px;

}


.header-right {

  display:
    flex;

  align-items:
    center;

  gap:
    20px;

}


.user-info {

  display:
    flex;

  align-items:
    center;

  gap:
    10px;

}


.user-text {

  display:
    flex;

  flex-direction:
    column;

}


.welcome {

  font-size:
    12px;

  color:
    #909399;

}


.user-name {

  font-size:
    14px;

  font-weight:
    600;

  color:
    #303133;

}


/* =========================================================
   主体
========================================================= */

.main {

  padding:
    0;

  background:
    #f5f7fa;

  overflow-y:
    auto;

}




.mobile-drawer-logo {
  height: 120px;
  padding: 20px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #304156;
  color: #fff;
  border-bottom: 1px solid rgba(255,255,255,.08);
}

.mobile-drawer-logo-icon {
  font-size: 28px;
  margin-bottom: 5px;
}

.mobile-drawer-logo-title {
  font-size: 19px;
  font-weight: 600;
  letter-spacing: .5px;
}

.mobile-drawer-logo-subtitle {
  margin-top: 5px;
  font-size: 13px;
  color: #aeb8c4;
}

:deep(.mobile-drawer .el-drawer__body) {
  padding: 0;
  background: #304156;
}

:deep(.mobile-drawer .el-menu-item) {
  margin: 4px 10px;
  border-radius: 6px;
}

/* =========================================================
   移动端响应式
========================================================= */

.mobile-menu-button {

  display: none;

  margin-right: 8px;

}

.mobile-drawer-menu {

  border-right: none;

}

@media (max-width: 768px) {

  .layout {
    min-height: 100vh;
    height: 100dvh;
    width: 100%;
  }

  .aside {
    display: none;
  }

  .mobile-menu-button {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    padding: 0;
    flex: 0 0 auto;
  }

  .header {
    height: 56px !important;
    min-height: 56px !important;
    padding: 0 12px !important;
    gap: 8px;
  }

  .header-left {
    min-width: 0;
    flex: 1;
    gap: 6px !important;
    overflow: hidden;
  }

  .system-name,
  .system-title {
    font-size: 16px !important;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .system-role {
    flex: 0 0 auto;
    padding: 3px 7px !important;
    font-size: 11px !important;
  }

  .divider,
  .current-page {
    display: none;
  }

  .header-right {
    flex: 0 0 auto;
    gap: 6px !important;
  }

  .user-text,
  .teacher-name,
  .admin-text {
    display: none !important;
  }

  .user-info,
  .admin-info {
    gap: 0 !important;
  }

  .header-right .el-button {
    width: 40px;
    height: 40px;
    padding: 0;
    margin: 0;
  }

  .header-right .el-button .el-icon {
    margin: 0;
  }

  .main {
    padding: 12px !important;
    min-height: calc(100dvh - 56px) !important;
    overflow-x: hidden;
  }
}

@media (max-width: 480px) {

  .header {
    padding: 0 8px !important;
  }

  .system-name,
  .system-title {
    font-size: 15px !important;
  }

  .main {
    padding: 10px !important;
  }
}

</style>
