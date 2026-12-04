<template>

  <div class="poverty-center">

    <el-alert
      v-if="loaded && !canManage"
      type="warning"
      :closable="false"
      show-icon
      title="没有访问权限"
      description="当前账号没有访问此功能的权限。"
    />

    <el-card
      v-else-if="canManage"
      shadow="never"
      class="page-card"
    >

      <template #header>

        <div class="card-header">

          <div class="card-title">
            {{ gradesOnly ? '贫困生成绩管理' : '贫困生管理' }}
          </div>

        </div>

      </template>

      <el-tabs v-model="activeTab">

        <!-- =================================================
             困难学生
        ================================================== -->

        <el-tab-pane
          v-if="!gradesOnly"
          label="困难学生"
          name="students"
        >

          <div class="toolbar">

            <el-input
              v-model="studentKeyword"
              placeholder="姓名 / 学号 / 班级"
              clearable
              class="search-input"
              @keyup.enter="loadStudents"
              @clear="loadStudents"
            />

            <el-select
              v-model="studentLevel"
              placeholder="全部等级"
              clearable
              class="level-select"
              @change="loadStudents"
            >
              <el-option
                label="全部等级"
                :value="0"
              />
              <el-option
                label="困难"
                :value="1"
              />
              <el-option
                label="特殊困难"
                :value="2"
              />
            </el-select>

            <el-radio-group
              v-model="studentImportMode"
              size="small"
            >
              <el-radio-button value="replace">
                覆盖名单
              </el-radio-button>
              <el-radio-button value="append">
                仅追加
              </el-radio-button>
            </el-radio-group>

            <el-button
              type="primary"
              plain
              :loading="downloading"
              @click="downloadTemplate('students')"
            >
              下载模板
            </el-button>

            <el-upload
              action=""
              :auto-upload="false"
              :show-file-list="false"
              accept=".xlsx,.xls"
              :on-change="(file) => handleImport('students', file)"
            >
              <el-button
                type="success"
                plain
                :loading="importing"
              >
                导入名单
              </el-button>
            </el-upload>

            <el-button @click="loadStudents">
              刷新
            </el-button>

          </div>

          <div class="hint">
            覆盖名单：以本次表格为准，表中没有的原困难学生会被取消困难标记；
            仅追加：只新增 / 修正，不清空原名单。
          </div>

          <el-table
            v-loading="studentLoading"
            :data="studentRows"
            border
            stripe
            size="small"
          >
            <el-table-column
              prop="studentNo"
              label="学号"
              width="140"
            />
            <el-table-column
              prop="realName"
              label="姓名"
              width="110"
            />
            <el-table-column
              prop="className"
              label="班级"
              width="140"
            />
            <el-table-column
              prop="major"
              label="专业"
              min-width="180"
            />
            <el-table-column
              label="贫困等级"
              width="120"
            >
              <template #default="{ row }">

                <el-tag
                  :type="row.povertyLevel === 2 ? 'danger' : 'warning'"
                  size="small"
                >
                  {{ row.povertyLevelText }}
                </el-tag>

              </template>
            </el-table-column>

            <el-table-column
              label="操作"
              width="200"
              fixed="right"
            >
              <template #default="{ row }">

                <el-dropdown
                  trigger="click"
                  @command="(level) => handleLevelChange(row, level)"
                >

                  <el-button
                    size="small"
                    type="primary"
                    plain
                  >
                    改等级
                  </el-button>

                  <template #dropdown>

                    <el-dropdown-menu>

                      <el-dropdown-item :command="1">
                        困难
                      </el-dropdown-item>

                      <el-dropdown-item :command="2">
                        特殊困难
                      </el-dropdown-item>

                    </el-dropdown-menu>

                  </template>

                </el-dropdown>

                <el-button
                  size="small"
                  type="danger"
                  plain
                  style="margin-left: 8px"
                  @click="handleRemove(row)"
                >
                  删除
                </el-button>

              </template>
            </el-table-column>
          </el-table>

        </el-tab-pane>


        <!-- =================================================
             参加活动
        ================================================== -->

        <el-tab-pane
          label="参加活动"
          v-if="!gradesOnly"
          name="activities"
        >

          <div class="toolbar">

            <el-select
              v-model="activityFilter"
              placeholder="全部活动"
              clearable
              filterable
              allow-create
              class="level-select"
              @change="loadActivities"
            >
              <el-option
                v-for="item in activityNames"
                :key="item"
                :label="item"
                :value="item"
              />
            </el-select>

            <el-input
              v-model="activityKeyword"
              placeholder="姓名 / 学号 / 活动名称"
              clearable
              class="search-input"
              @keyup.enter="loadActivities"
              @clear="loadActivities"
            />

            <el-button
              type="primary"
              plain
              :loading="downloading"
              @click="downloadTemplate('activities')"
            >
              下载模板
            </el-button>

            <el-upload
              action=""
              :auto-upload="false"
              :show-file-list="false"
              accept=".xlsx,.xls"
              :on-change="(file) => handleImport('activities', file)"
            >
              <el-button
                type="success"
                plain
                :loading="importing"
              >
                导入活动情况
              </el-button>
            </el-upload>

            <el-button
              type="warning"
              plain
              @click="openAppendDialog"
            >
              追加活动
            </el-button>

            <el-button @click="loadActivities">
              刷新
            </el-button>

          </div>

          <el-table
            v-loading="activityLoading"
            :data="activityRows"
            border
            stripe
            size="small"
          >
            <el-table-column
              prop="studentNo"
              label="学号"
              width="140"
            />
            <el-table-column
              prop="realName"
              label="姓名"
              width="110"
            />
            <el-table-column
              prop="className"
              label="班级"
              width="140"
            />
            <el-table-column
              prop="activityName"
              label="活动名称"
              min-width="200"
            />
            <el-table-column
              prop="activityDate"
              label="时间"
              width="130"
            />
            <el-table-column
              prop="remark"
              label="备注"
              min-width="160"
            />
            <el-table-column
              prop="povertyLevelText"
              label="贫困等级"
              width="110"
            />

            <el-table-column
              label="操作"
              width="100"
              fixed="right"
            >
              <template #default="{ row }">

                <el-button
                  size="small"
                  type="danger"
                  plain
                  @click="handleDeleteActivity(row)"
                >
                  删除
                </el-button>

              </template>
            </el-table-column>
          </el-table>

        </el-tab-pane>


        <!-- =================================================
             获奖情况
        ================================================== -->

        <el-tab-pane
          label="获奖情况"
          v-if="!gradesOnly"
          name="awards"
        >

          <div class="toolbar">

            <el-input
              v-model="awardKeyword"
              placeholder="姓名 / 学号 / 获奖名称"
              clearable
              class="search-input"
              @keyup.enter="loadAwards"
              @clear="loadAwards"
            />

            <el-button @click="loadAwards">
              刷新
            </el-button>

            <span class="hint">
              数据来源：学生个人证书申报（审核状态以申报记录为准）
            </span>

          </div>

          <el-table
            v-loading="awardLoading"
            :data="awardRows"
            border
            stripe
            size="small"
          >
            <el-table-column
              prop="studentNo"
              label="学号"
              width="140"
            />
            <el-table-column
              prop="realName"
              label="姓名"
              width="110"
            />
            <el-table-column
              prop="className"
              label="班级"
              width="140"
            />
            <el-table-column
              prop="awardName"
              label="获奖名称"
              min-width="220"
            />
            <el-table-column
              prop="awardLevel"
              label="级别"
              width="110"
            />
            <el-table-column
              prop="awardGrade"
              label="等级"
              width="110"
            />
            <el-table-column
              prop="awardTime"
              label="获奖时间"
              width="130"
            />
            <el-table-column
              prop="povertyLevelText"
              label="贫困等级"
              width="110"
            />
            <el-table-column
              label="审核状态"
              width="110"
            >
              <template #default="{ row }">

                <el-tag
                  :type="row.status === 1 ? 'success' : (row.status === 2 ? 'info' : 'warning')"
                  size="small"
                >
                  {{ row.statusText }}
                </el-tag>

              </template>
            </el-table-column>
            <el-table-column
              prop="score"
              label="加分"
              width="90"
            />
          </el-table>

        </el-tab-pane>


        <!-- =================================================
             科研情况
        ================================================== -->

        <el-tab-pane
          label="科研情况"
          v-if="!gradesOnly"
          name="research"
        >

          <div class="toolbar">

            <el-input
              v-model="researchKeyword"
              placeholder="姓名 / 学号 / 项目名称"
              clearable
              class="search-input"
              @keyup.enter="loadResearch"
              @clear="loadResearch"
            />

            <el-button @click="loadResearch">
              刷新
            </el-button>

            <span class="hint">
              数据来源：学生科研申报（审核流程与个人证书一致）
            </span>

          </div>

          <el-table
            v-loading="researchLoading"
            :data="researchRows"
            border
            stripe
            size="small"
          >
            <el-table-column prop="studentNo" label="学号" width="140" />
            <el-table-column prop="realName" label="姓名" width="110" />
            <el-table-column prop="className" label="班级" width="140" />
            <el-table-column prop="awardName" label="项目 / 成果名称" min-width="220" />
            <el-table-column label="成果类型" width="100">
              <template #default="{ row }">
                {{ categoryText(row.awardCategory) }}
              </template>
            </el-table-column>
            <el-table-column prop="awardTime" label="时间" width="120" />
            <el-table-column prop="povertyLevelText" label="贫困等级" width="110" />
            <el-table-column label="审核状态" width="110">
              <template #default="{ row }">

                <el-tag
                  :type="row.status === 1 ? 'success' : (row.status === 2 ? 'info' : 'warning')"
                  size="small"
                >
                  {{ row.statusText }}
                </el-tag>

              </template>
            </el-table-column>
            <el-table-column prop="score" label="加分" width="90" />
          </el-table>

        </el-tab-pane>


        <!-- =================================================
             大创立项
        ================================================== -->

        <el-tab-pane
          label="大创立项"
          v-if="!gradesOnly"
          name="innovation"
        >

          <div class="toolbar">

            <el-input
              v-model="innovationKeyword"
              placeholder="姓名 / 学号 / 项目名称"
              clearable
              class="search-input"
              @keyup.enter="loadInnovation"
              @clear="loadInnovation"
            />

            <el-button @click="loadInnovation">
              刷新
            </el-button>

            <span class="hint">
              数据来源：学生大创项目申报（审核流程与个人证书一致）
            </span>

          </div>

          <el-table
            v-loading="innovationLoading"
            :data="innovationRows"
            border
            stripe
            size="small"
          >
            <el-table-column prop="studentNo" label="学号" width="140" />
            <el-table-column prop="realName" label="姓名" width="110" />
            <el-table-column prop="className" label="班级" width="140" />
            <el-table-column prop="awardName" label="项目名称" min-width="220" />
            <el-table-column prop="awardLevel" label="级别" width="110" />
            <el-table-column prop="awardGrade" label="本人角色" width="130" />
            <el-table-column prop="awardTime" label="立项时间" width="120" />
            <el-table-column prop="povertyLevelText" label="贫困等级" width="110" />
            <el-table-column label="审核状态" width="110">
              <template #default="{ row }">

                <el-tag
                  :type="row.status === 1 ? 'success' : (row.status === 2 ? 'info' : 'warning')"
                  size="small"
                >
                  {{ row.statusText }}
                </el-tag>

              </template>
            </el-table-column>
            <el-table-column prop="score" label="加分" width="90" />
          </el-table>

        </el-tab-pane>


        <!-- =================================================
             成绩与排名
        ================================================== -->

        <el-tab-pane
          label="成绩与排名"
          name="grades"
        >

          <div class="toolbar">

            <el-select
              v-model="gradeSemester"
              placeholder="学期"
              clearable
              class="level-select"
              @change="loadGrades"
            >
              <el-option
                v-for="item in semesters"
                :key="item"
                :label="item"
                :value="item"
              />
            </el-select>

            <el-input
              v-model="gradeKeyword"
              placeholder="姓名 / 学号 / 班级"
              clearable
              class="search-input"
              @keyup.enter="loadGrades"
              @clear="loadGrades"
            />

            <el-button
              type="primary"
              plain
              :loading="downloading"
              @click="downloadTemplate('grades')"
            >
              下载模板
            </el-button>

            <el-upload
              action=""
              :auto-upload="false"
              :show-file-list="false"
              accept=".xlsx,.xls"
              :on-change="(file) => handleImport('grades', file)"
            >
              <el-button
                type="success"
                plain
                :loading="importing"
              >
                导入成绩
              </el-button>
            </el-upload>

            <el-button @click="loadGrades">
              刷新
            </el-button>

            <el-button
              v-if="canDeleteSemester && gradeSemester"
              type="danger"
              plain
              :loading="deletingSemester"
              @click="handleDeleteSemester"
            >
              删除本学期成绩
            </el-button>

          </div>

          <div class="hint rank-hint">
            导入时填了排名就以导入的排名为准（可写 3 或 3/42）；
            未填时按已导入成绩在同班级 / 同专业内自动计算，同分并列。
          </div>

          <el-table
            v-loading="gradeLoading"
            :data="gradeRows"
            border
            stripe
            size="small"
          >
            <el-table-column
              prop="studentNo"
              label="学号"
              width="140"
              fixed
            />
            <el-table-column
              prop="realName"
              label="姓名"
              width="100"
              fixed
            />
            <el-table-column
              prop="className"
              label="班级"
              width="130"
            />
            <el-table-column
              prop="major"
              label="专业"
              min-width="160"
            />
            <el-table-column
              prop="semester"
              label="学期"
              width="130"
            />
            <el-table-column
              prop="studyScore"
              label="学习成绩"
              width="100"
            />
            <el-table-column
              label="学习-班级排名"
              width="130"
            >
              <template #default="{ row }">
                {{ rankText(row.classRankStudy, row.classSizeStudy) }}
              </template>
            </el-table-column>
            <el-table-column
              label="学习-专业排名"
              width="130"
            >
              <template #default="{ row }">
                {{ rankText(row.majorRankStudy, row.majorSizeStudy) }}
              </template>
            </el-table-column>
            <el-table-column
              prop="comprehensiveScore"
              label="综测成绩"
              width="100"
            />
            <el-table-column
              label="综测-班级排名"
              width="130"
            >
              <template #default="{ row }">
                {{ rankText(row.classRankComprehensive, row.classSizeComprehensive) }}
              </template>
            </el-table-column>
            <el-table-column
              label="综测-专业排名"
              width="130"
            >
              <template #default="{ row }">
                {{ rankText(row.majorRankComprehensive, row.majorSizeComprehensive) }}
              </template>
            </el-table-column>
            <el-table-column
              prop="povertyLevelText"
              label="贫困等级"
              width="110"
            />
          </el-table>

        </el-tab-pane>

      </el-tabs>

    </el-card>


    <!-- 追加活动 -->

    <el-dialog
      v-model="appendVisible"
      title="追加活动"
      width="560px"
    >

      <el-form label-width="90px">

        <el-form-item
          label="活动名称"
          required
        >

          <el-select
            v-model="appendName"
            placeholder="选择已有活动，或直接输入新活动名称"
            filterable
            allow-create
            default-first-option
            class="full"
          >

            <el-option
              v-for="item in activityNames"
              :key="item"
              :label="item"
              :value="item"
            />

          </el-select>

        </el-form-item>

        <el-form-item label="活动时间">

          <el-date-picker
            v-model="appendDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择活动日期（可不填）"
            class="full"
          />

        </el-form-item>

        <el-form-item
          label="学生名单"
          required
        >

          <div class="append-actions">

            <el-button
              type="primary"
              plain
              :loading="downloading"
              @click="downloadAppendTemplate"
            >
              下载模板
            </el-button>

            <el-upload
              action=""
              :auto-upload="false"
              :show-file-list="false"
              accept=".xlsx,.xls"
              :on-change="handleAppendFileChange"
            >
              <el-button
                type="success"
                plain
              >
                选择表格
              </el-button>
            </el-upload>

          </div>

          <div
            v-if="appendFile"
            class="hint"
          >
            已选择：{{ appendFile.name }}
          </div>

          <div class="hint">
            表格列：学号、姓名、班级；表中学生将追加到上面的活动，不影响已有记录。
          </div>

        </el-form-item>

      </el-form>

      <template #footer>

        <el-button @click="appendVisible = false">
          取消
        </el-button>

        <el-button
          type="primary"
          :loading="appending"
          @click="submitAppendActivity"
        >
          确认追加
        </el-button>

      </template>

    </el-dialog>


    <!-- 导入结果 -->

    <el-dialog
      v-model="importVisible"
      title="导入结果"
      width="560px"
    >

      <p class="import-message">
        {{ importMessage }}
      </p>

      <el-table
        v-if="importErrors.length"
        :data="importErrors"
        border
        size="small"
        max-height="320"
      >
        <el-table-column
          prop="row"
          label="行号"
          width="80"
        />
        <el-table-column
          prop="studentNo"
          label="学号"
          width="140"
        />
        <el-table-column
          prop="message"
          label="原因"
          min-width="220"
        />
      </el-table>

      <template #footer>

        <el-button
          type="primary"
          @click="importVisible = false"
        >
          知道了
        </el-button>

      </template>

    </el-dialog>

  </div>

</template>


<script setup>

import { ref, onMounted } from 'vue'

import { ElMessage, ElMessageBox } from 'element-plus'

import {
  getPovertyCenterPermission,
  listPovertyStudents,
  downloadPovertyStudentsTemplate,
  importPovertyStudents,
  updatePovertyStudentLevel,
  removePovertyStudent,
  listPovertyActivities,
  downloadPovertyActivitiesTemplate,
  importPovertyActivities,
  listPovertyActivityNames,
  downloadPovertyActivityAppendTemplate,
  appendPovertyActivity,
  deletePovertyActivity,
  listPovertyAwards,
  listPovertyGrades,
  listPovertyGradeSemesters,
  downloadPovertyGradesTemplate,
  importPovertyGrades,
  deletePovertyGradesBySemester,
} from '@/api/povertyCenter'


const XLSX_MIME =
  'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'


/* ---------------- 权限 ---------------- */

const loaded = ref(false)

const canManage = ref(false)


/* ---------------- 状态 ---------------- */

const props = defineProps({ gradesOnly: Boolean })
const activeTab = ref(props.gradesOnly ? 'grades' : 'students')

const downloading = ref(false)

const importing = ref(false)

const importVisible = ref(false)

const importMessage = ref('')

const importErrors = ref([])


/* ---------------- 困难学生 ---------------- */

const studentLoading = ref(false)

const studentKeyword = ref('')

const studentLevel = ref(0)

const studentRows = ref([])

/* 困难学生导入模式：replace = 覆盖名单，append = 仅追加 */
const studentImportMode = ref('replace')


/* ---------------- 参加活动 ---------------- */

const activityLoading = ref(false)

const activityKeyword = ref('')

const activityRows = ref([])

/* 活动筛选：选中某个活动名称 */
const activityFilter = ref('')

/* 已导入的活动名称（筛选 + 追加活动下拉） */
const activityNames = ref([])

/* 追加活动弹窗 */
const appendVisible = ref(false)

const appending = ref(false)

const appendName = ref('')

const appendDate = ref('')

const appendFile = ref(null)


/* ---------------- 获奖情况 ---------------- */

const awardLoading = ref(false)

const awardKeyword = ref('')

const awardRows = ref([])


/* ---------------- 科研情况 ---------------- */

const researchLoading = ref(false)

const researchKeyword = ref('')

const researchRows = ref([])


/* ---------------- 大创立项 ---------------- */

const innovationLoading = ref(false)

const innovationKeyword = ref('')

const innovationRows = ref([])


/* ---------------- 成绩与排名 ---------------- */

const gradeLoading = ref(false)

const gradeKeyword = ref('')

const gradeSemester = ref('')

const semesters = ref([])

const gradeRows = ref([])

/* 是否显示「删除本学期成绩」（仅管理员） */
const canDeleteSemester = ref(false)

const deletingSemester = ref(false)


/* =========================================================
 * 权限
 * ========================================================= */

async function loadPermission() {

  try {

    const res = await getPovertyCenterPermission()

    const permission = props.gradesOnly ? res?.data?.canManageGrades : res?.data?.canManage
    canManage.value = permission === true || Number(permission) === 1

    canDeleteSemester.value =
      res?.data?.canDeleteSemester === true ||
      Number(res?.data?.canDeleteSemester) === 1

  } catch (error) {

    console.error('获取贫困生管理权限失败：', error)

    canManage.value = false

  } finally {

    loaded.value = true

  }

}


/* =========================================================
 * 查询
 * ========================================================= */

async function loadStudents() {

  studentLoading.value = true

  try {

    const res = await listPovertyStudents({
      keyword: studentKeyword.value || undefined,
      level: studentLevel.value || undefined,
    })

    studentRows.value = Array.isArray(res?.data) ? res.data : []

  } catch (error) {

    ElMessage.error(error?.message || '加载困难学生失败')

  } finally {

    studentLoading.value = false

  }

}


async function loadActivities() {

  activityLoading.value = true

  try {

    const res = await listPovertyActivities({
      keyword: activityKeyword.value || undefined,
      activityName: activityFilter.value || undefined,
    })

    activityRows.value = Array.isArray(res?.data) ? res.data : []

  } catch (error) {

    ElMessage.error(error?.message || '加载活动情况失败')

  } finally {

    activityLoading.value = false

  }

}


async function loadAwards() {

  awardLoading.value = true

  try {

    const res = await listPovertyAwards({
      keyword: awardKeyword.value || undefined,
    })

    awardRows.value = Array.isArray(res?.data) ? res.data : []

  } catch (error) {

    ElMessage.error(error?.message || '加载获奖情况失败')

  } finally {

    awardLoading.value = false

  }

}


async function loadResearch() {

  researchLoading.value = true

  try {

    const res = await listPovertyAwards({
      keyword: researchKeyword.value || undefined,
      projectType: 'RESEARCH',
    })

    researchRows.value = Array.isArray(res?.data) ? res.data : []

  } catch (error) {

    ElMessage.error(error?.message || '加载科研情况失败')

  } finally {

    researchLoading.value = false

  }

}


async function loadInnovation() {

  innovationLoading.value = true

  try {

    const res = await listPovertyAwards({
      keyword: innovationKeyword.value || undefined,
      projectType: 'INNOVATION',
    })

    innovationRows.value = Array.isArray(res?.data) ? res.data : []

  } catch (error) {

    ElMessage.error(error?.message || '加载大创立项失败')

  } finally {

    innovationLoading.value = false

  }

}


async function loadActivityNames() {

  try {

    const res = await listPovertyActivityNames()

    activityNames.value = Array.isArray(res?.data) ? res.data : []

  } catch (error) {

    activityNames.value = []

  }

}


/* =========================================================
 * 追加活动 / 删除单条活动记录
 * ========================================================= */

function openAppendDialog() {

  appendName.value = ''

  appendDate.value = ''

  appendFile.value = null

  appendVisible.value = true

  loadActivityNames()

}


function handleAppendFileChange(file) {

  appendFile.value = file || null

}


async function downloadAppendTemplate() {

  downloading.value = true

  try {

    const response = await downloadPovertyActivityAppendTemplate()

    if (
      response instanceof Blob &&
      (response.type || '').includes('json')
    ) {

      let message = '下载模板失败'

      try {

        const data = JSON.parse(await response.text())

        message = data?.message || message

      } catch (e) {

        // 保持默认提示

      }

      ElMessage.error(message)

      return

    }

    const blob = new Blob(
      [response?.data || response],
      { type: XLSX_MIME },
    )

    const url = window.URL.createObjectURL(blob)

    const link = document.createElement('a')

    link.href = url

    link.download = '活动参与学生导入模板.xlsx'

    document.body.appendChild(link)

    link.click()

    document.body.removeChild(link)

    window.URL.revokeObjectURL(url)

  } catch (error) {

    ElMessage.error(error?.message || '下载模板失败')

  } finally {

    downloading.value = false

  }

}


async function submitAppendActivity() {

  if (!appendName.value || !appendName.value.trim()) {

    ElMessage.warning('请填写或选择活动名称')

    return
  }

  if (!appendFile.value || !appendFile.value.raw) {

    ElMessage.warning('请选择学生名单表格')

    return
  }

  appending.value = true

  try {

    const formData = new FormData()

    formData.append('file', appendFile.value.raw)

    formData.append('activityName', appendName.value.trim())

    if (appendDate.value) {
      formData.append('activityDate', appendDate.value)
    }

    const res = await appendPovertyActivity(formData)

    if (Number(res?.code) !== 200) {

      ElMessage.error(res?.message || '追加活动失败')

      return

    }

    const data = res?.data || {}

    importMessage.value = data.message || '追加完成'

    importErrors.value = Array.isArray(data.errors) ? data.errors : []

    importVisible.value = true

    appendVisible.value = false

    ElMessage.success(importMessage.value)

    await refresh('activities')

  } catch (error) {

    ElMessage.error(
      error?.response?.data?.message ||
      error?.message ||
      '追加活动失败'
    )

  } finally {

    appending.value = false

  }

}


async function handleDeleteActivity(row) {

  if (!row) {
    return
  }

  try {

    await ElMessageBox.confirm(
      `确定删除「${row.realName}」在「${row.activityName}」中的参与记录吗？`,
      '删除活动记录',
      {
        type: 'warning',
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
      }
    )

  } catch (error) {

    return

  }

  try {

    const res = await deletePovertyActivity(row.id)

    if (Number(res?.code) !== 200) {

      ElMessage.error(res?.message || '删除失败')

      return

    }

    ElMessage.success(res?.data?.message || '已删除')

    await refresh('activities')

  } catch (error) {

    ElMessage.error(
      error?.response?.data?.message ||
      error?.message ||
      '删除失败'
    )

  }

}


async function handleDeleteSemester() {

  if (!gradeSemester.value) {

    ElMessage.warning('请先选择学期')

    return
  }

  try {

    await ElMessageBox.confirm(
      `确定删除「${gradeSemester.value}」的全部成绩与排名吗？该学期的成绩和排名数据将不可恢复。`,
      '删除学期成绩',
      {
        type: 'warning',
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
      }
    )

  } catch (error) {

    return

  }

  deletingSemester.value = true

  try {

    const res = await deletePovertyGradesBySemester(gradeSemester.value)

    if (Number(res?.code) !== 200) {

      ElMessage.error(res?.message || '删除失败')

      return

    }

    ElMessage.success(res?.data?.message || '已删除')

    gradeSemester.value = ''

    gradeRows.value = []

    await loadSemesters()

    await loadGrades()

  } catch (error) {

    ElMessage.error(
      error?.response?.data?.message ||
      error?.message ||
      '删除失败'
    )

  } finally {

    deletingSemester.value = false

  }

}


async function loadSemesters() {

  try {

    const res = await listPovertyGradeSemesters()

    semesters.value = Array.isArray(res?.data) ? res.data : []

    if (!gradeSemester.value && semesters.value.length) {
      gradeSemester.value = semesters.value[0]
    }

  } catch (error) {

    semesters.value = []

  }

}


async function loadGrades() {

  gradeLoading.value = true

  try {

    const res = await listPovertyGrades({
      semester: gradeSemester.value || undefined,
      keyword: gradeKeyword.value || undefined,
    })

    gradeRows.value = Array.isArray(res?.data) ? res.data : []

  } catch (error) {

    ElMessage.error(error?.message || '加载成绩失败')

  } finally {

    gradeLoading.value = false

  }

}


/* =========================================================
 * 模板下载
 * ========================================================= */

const templateApi = {
  students: downloadPovertyStudentsTemplate,
  activities: downloadPovertyActivitiesTemplate,
  grades: downloadPovertyGradesTemplate,
}

const templateNames = {
  students: '困难学生名单导入模板.xlsx',
  activities: '贫困生参加活动情况模板.xlsx',
  grades: '学生成绩导入模板.xlsx',
}


async function downloadTemplate(kind) {

  downloading.value = true

  try {

    const response = await templateApi[kind]()

    /* 后端出错时返回 JSON，需要提示真实原因 */
    if (
      response instanceof Blob &&
      (response.type || '').includes('json')
    ) {

      let message = '下载模板失败'

      try {

        const data = JSON.parse(await response.text())

        message = data?.message || message

      } catch (e) {

        // 保持默认提示

      }

      ElMessage.error(message)

      return

    }

    const blob = new Blob(
      [response?.data || response],
      { type: XLSX_MIME }
    )

    const url = window.URL.createObjectURL(blob)

    const link = document.createElement('a')

    link.href = url

    link.download = templateNames[kind]

    document.body.appendChild(link)

    link.click()

    document.body.removeChild(link)

    window.URL.revokeObjectURL(url)

  } catch (error) {

    ElMessage.error(error?.message || '下载模板失败')

  } finally {

    downloading.value = false

  }

}


/* =========================================================
 * 导入
 * ========================================================= */

const importApi = {
  students: importPovertyStudents,
  activities: importPovertyActivities,
  grades: importPovertyGrades,
}


async function handleImport(kind, file) {

  if (!file || !file.raw) {
    return
  }

  if (kind === 'students' && studentImportMode.value === 'replace') {

    try {

      await ElMessageBox.confirm(
        '本次导入将覆盖现有困难学生名单：表中未出现的原困难学生会取消困难标记。确认继续？',
        '覆盖导入确认',
        {
          type: 'warning',
          confirmButtonText: '确认覆盖',
          cancelButtonText: '取消',
        }
      )

    } catch (error) {

      return

    }

  }

  importing.value = true

  try {

    const formData = new FormData()

    formData.append('file', file.raw)

    if (kind === 'students') {
      formData.append('mode', studentImportMode.value)
    }

    const res = await importApi[kind](formData)

    if (Number(res?.code) !== 200) {

      ElMessage.error(res?.message || '导入失败')

      return

    }

    const data = res?.data || {}

    importMessage.value = data.message || '导入完成'

    importErrors.value = Array.isArray(data.errors) ? data.errors : []

    importVisible.value = true

    ElMessage.success(importMessage.value)

    await refresh(kind)

  } catch (error) {

    ElMessage.error(
      error?.response?.data?.message ||
      error?.message ||
      '导入失败'
    )

  } finally {

    importing.value = false

  }

}


/* =========================================================
 * 单个贫困生：改等级 / 删除
 * ========================================================= */

async function handleLevelChange(row, level) {

  if (!row || !level) {
    return
  }

  if (row.povertyLevel === level) {

    ElMessage.info('该学生已是此困难等级')

    return

  }

  try {

    const res = await updatePovertyStudentLevel(row.studentId, level)

    if (Number(res?.code) !== 200) {

      ElMessage.error(res?.message || '修改困难等级失败')

      return

    }

    ElMessage.success(res?.data?.message || '困难等级已更新')

    await loadStudents()

  } catch (error) {

    ElMessage.error(
      error?.response?.data?.message ||
      error?.message ||
      '修改困难等级失败'
    )

  }

}


async function handleRemove(row) {

  if (!row) {
    return
  }

  try {

    await ElMessageBox.confirm(
      `确定将「${row.realName}（${row.studentNo}）」从困难学生名单中移除吗？移除后不再显示为困难学生，历史活动与成绩记录会保留。`,
      '移除困难学生',
      {
        type: 'warning',
        confirmButtonText: '确定移除',
        cancelButtonText: '取消',
      }
    )

  } catch (error) {

    return

  }

  try {

    const res = await removePovertyStudent(row.studentId)

    if (Number(res?.code) !== 200) {

      ElMessage.error(res?.message || '移除失败')

      return

    }

    ElMessage.success(res?.data?.message || '已移除')

    await refresh('students')

  } catch (error) {

    ElMessage.error(
      error?.response?.data?.message ||
      error?.message ||
      '移除失败'
    )

  }

}


async function refresh(kind) {

  if (kind === 'students') {
    await loadStudents()

  } else if (kind === 'activities') {
    await loadActivities()
    await loadActivityNames()

  } else if (kind === 'grades') {
    await loadSemesters()
    await loadGrades()
  }

  await loadAwards()

  await loadResearch()

  await loadInnovation()

}


/* =========================================================
 * 工具
 * ========================================================= */

function categoryText(value) {

  if (!value) {
    return '-'
  }

  const labels = {
    A: 'A 类',
    B: 'B 类',
    C: 'C 类',
    OTHER: '其他类',
    PAPER: '论文',
    PATENT: '专利',
    SOFTWARE: '软著',
  }

  return labels[value] || value
}


function rankText(rank, size) {

  if (rank === null || rank === undefined) {
    return '-'
  }

  return size ? rank + ' / ' + size : String(rank)
}


/* =========================================================
 * 生命周期
 * ========================================================= */

onMounted(async () => {

  await loadPermission()

  if (!canManage.value) {
    return
  }

  await Promise.all(
    props.gradesOnly
      ? [loadSemesters()]
      : [
        loadStudents(),
        loadActivities(),
        loadActivityNames(),
        loadAwards(),
        loadResearch(),
        loadInnovation(),
        loadSemesters(),
      ],
  )

  await loadGrades()

})

</script>


<style scoped>

.poverty-center {
  padding: 16px;
}

.page-card {
  border-radius: 10px;
}

.card-header {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
}

.card-subtitle {
  font-size: 13px;
  color: #909399;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.search-input {
  width: 220px;
}

.level-select {
  width: 150px;
}

.hint {
  font-size: 12px;
  color: #909399;
}

.full {
  width: 100%;
}

.append-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.rank-hint {
  margin-bottom: 10px;
}

.import-message {
  margin: 0 0 12px;
  font-size: 14px;
  color: #303133;
}

@media (max-width: 820px) {

  .poverty-center {
    padding: 10px;
  }

  .search-input,
  .level-select {
    width: 100%;
  }

}

</style>
