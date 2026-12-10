<template>
  <div class="department-page">
    <div class="page-header">
      <div>
        <h2>组织管理</h2>
        <p>管理部门、大社团与小社团；点击“成员”可查看并管理该组织的学生</p>
      </div>
      <el-button type="primary" @click="openAddDialog">
        <el-icon><Plus /></el-icon>
        新增组织
      </el-button>
    </div>

    <el-card shadow="never">
      <el-table
        :key="isMobile ? 'mobile' : 'desktop'"
        v-loading="loading"
        :data="departments"
        stripe
      >
        <el-table-column prop="name" label="组织名称" :min-width="isMobile ? 130 : 200" />
        <el-table-column label="类型" :width="isMobile ? 88 : 110">
          <template #default="scope">
            <el-tag :type="typeTagOf(scope.row.departmentType)">
              {{ typeNameOf(scope.row.departmentType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column
          v-if="!isMobile"
          label="所属大社团"
          min-width="150"
        >
          <template #default="scope">
            {{ parentNameOf(scope.row) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" :width="isMobile ? 78 : 110">
          <template #default="scope">
            <el-tag :type="Number(scope.row.status) === 1 ? 'success' : 'info'">
              {{ Number(scope.row.status) === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column
          v-if="!isMobile"
          prop="createTime"
          label="创建时间"
          min-width="180"
        />
        <el-table-column label="操作" :width="isMobile ? 92 : 260" fixed="right">
          <template #default="scope">
            <!--
              手机端：操作列收成下拉，
              避免固定列过宽遮住左侧可滑动的部门名称。
            -->
            <el-dropdown
              v-if="isMobile"
              trigger="click"
              @command="(command) => handleRowAction(command, scope.row)"
            >
              <el-button link type="primary">
                操作
                <el-icon class="action-arrow"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="members">成员</el-dropdown-item>
                  <el-dropdown-item command="edit">编辑</el-dropdown-item>
                  <el-dropdown-item
                    :command="Number(scope.row.status) === 1 ? 'disable' : 'enable'"
                  >
                    {{ Number(scope.row.status) === 1 ? '停用' : '启用' }}
                  </el-dropdown-item>
                  <el-dropdown-item
                    command="delete"
                    divided
                  >
                    删除
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>

            <template v-else>
              <el-button link type="primary" @click="openMemberDialog(scope.row)">成员</el-button>
              <el-button link type="primary" @click="openEditDialog(scope.row)">编辑</el-button>
              <el-button
                v-if="Number(scope.row.status) === 1"
                link
                type="danger"
                @click="changeStatus(scope.row, false)"
              >停用</el-button>
              <el-button
                v-else
                link
                type="success"
                @click="changeStatus(scope.row, true)"
              >启用</el-button>
              <el-button
                link
                type="danger"
                @click="deleteDepartmentRow(scope.row)"
              >删除</el-button>
            </template>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无部门，请先新增部门" />
        </template>
      </el-table>
    </el-card>

    <!-- ========================= -->
    <!-- 部门成员管理 -->
    <!-- ========================= -->
    <el-dialog
      v-model="memberDialogVisible"
      :title="`部门成员 - ${currentDepartment?.name || ''}`"
      :width="isMobile ? '94%' : '780px'"
      destroy-on-close
    >
      <div class="member-add">
        <el-select
          v-model="addForm.userId"
          class="member-select"
          filterable
          clearable
          :loading="studentLoading"
          placeholder="搜索并选择学生（姓名 / 学号）"
        >
          <el-option
            v-for="student in studentOptions"
            :key="student.id"
            :label="`${student.realName}（${student.studentNo}）`"
            :value="student.id"
          />
        </el-select>

        <el-select
          v-model="addForm.position"
          class="position-select"
          placeholder="职位"
        >
          <el-option
            v-for="item in positionOptions"
            :key="item"
            :label="item"
            :value="item"
          />
        </el-select>

        <el-button type="primary" :loading="adding" @click="submitAddMember">
          添加成员
        </el-button>
      </div>

      <el-table
        v-loading="membersLoading"
        :data="members"
        stripe
        max-height="420"
      >
        <el-table-column prop="realName" label="姓名" min-width="120" />
        <el-table-column prop="studentNo" label="学号" min-width="140" />
        <el-table-column prop="className" label="班级" min-width="140" />
        <el-table-column prop="position" label="职位" width="100" />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="scope">
            <el-button link type="danger" @click="removeMember(scope.row)">移出</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="该部门暂无成员" />
        </template>
      </el-table>

      <template #footer>
        <el-button @click="memberDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="dialogVisible"
      :title="editId ? '编辑部门' : '新增部门'"
      :width="isMobile ? '90%' : '460px'"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="96px"
        @submit.prevent
      >
        <el-form-item label="组织名称" prop="name">
          <el-input
            v-model="form.name"
            placeholder="请输入组织名称（全局唯一）"
            maxlength="100"
            show-word-limit
            @keyup.enter="submitForm"
          />
        </el-form-item>

        <el-form-item label="组织类型" prop="departmentType">
          <el-select v-model="form.departmentType" style="width: 100%">
            <el-option label="部门" :value="1" />
            <el-option label="大社团" :value="2" />
            <el-option label="小社团" :value="3" />
          </el-select>
        </el-form-item>

        <el-form-item
          v-if="Number(form.departmentType) === 3"
          label="所属大社团"
          prop="parentId"
        >
          <el-select
            v-model="form.parentId"
            style="width: 100%"
            filterable
            placeholder="请选择所属大社团"
          >
            <el-option
              v-for="item in bigClubOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Plus } from '@element-plus/icons-vue'
import {
  addDepartment,
  addDepartmentMember,
  deleteDepartment,
  disableDepartment,
  enableDepartment,
  getDepartmentManageList,
  getDepartmentMembers,
  removeDepartmentMember,
  updateDepartment
} from '@/api/department'
import { getAllStudents } from '@/api/student'

const departments = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editId = ref(null)
const formRef = ref(null)
const form = reactive({
  name: '',
  departmentType: 1,
  parentId: null
})

/* 组织类型：1 = 部门，2 = 大社团，3 = 小社团 */
const TYPE_DEPARTMENT = 1
const TYPE_BIG_CLUB = 2
const TYPE_SMALL_CLUB = 3

function typeNameOf(type) {
  const value = Number(type || TYPE_DEPARTMENT)
  if (value === TYPE_BIG_CLUB) return '大社团'
  if (value === TYPE_SMALL_CLUB) return '小社团'
  return '部门'
}

function typeTagOf(type) {
  const value = Number(type || TYPE_DEPARTMENT)
  if (value === TYPE_BIG_CLUB) return 'warning'
  if (value === TYPE_SMALL_CLUB) return 'success'
  return 'primary'
}

function parentNameOf(row) {
  if (!row || Number(row.departmentType) !== TYPE_SMALL_CLUB) {
    return '-'
  }
  const parent = departments.value.find(item => item.id === row.parentId)
  return parent?.name || '-'
}

/* 可选的上级大社团（编辑时排除自身） */
const bigClubOptions = computed(() =>
  departments.value.filter(
    item =>
      Number(item.departmentType) === TYPE_BIG_CLUB &&
      item.id !== editId.value
  )
)

/* 职位选项随组织类型变化，但权限层级一致 */
const positionOptions = computed(() => {
  const type = Number(
    currentDepartment.value?.departmentType || TYPE_DEPARTMENT
  )

  if (type === TYPE_BIG_CLUB) {
    return ['干事', '副理事长', '理事长', '副主席', '主席']
  }

  if (type === TYPE_SMALL_CLUB) {
    return ['干事', '副部长', '部长', '副主任', '主任']
  }

  return ['干事', '副部长', '部长', '副站长', '站长']
})

/* 手机端布局开关（<= 768px） */
const isMobile = ref(false)

function syncViewport() {
  isMobile.value = window.innerWidth <= 768
}
const rules = {
  name: [{ required: true, message: '请输入组织名称', trigger: 'blur' }],
  departmentType: [{ required: true, message: '请选择组织类型', trigger: 'change' }],
  parentId: [
    {
      validator: (rule, value, callback) => {
        if (Number(form.departmentType) === TYPE_SMALL_CLUB && !value) {
          callback(new Error('小社团必须选择所属大社团'))
          return
        }
        callback()
      },
      trigger: 'change'
    }
  ]
}

/* 部门成员 */
const memberDialogVisible = ref(false)
const currentDepartment = ref(null)
const members = ref([])
const membersLoading = ref(false)
const studentOptions = ref([])
const studentLoading = ref(false)
const studentsLoaded = ref(false)
const adding = ref(false)
const addForm = reactive({ userId: null, position: '' })

async function loadDepartments() {
  loading.value = true
  try {
    const res = await getDepartmentManageList()
    if (res?.code === 200) {
      departments.value = Array.isArray(res.data) ? res.data : []
    } else {
      ElMessage.error(res?.message || '部门列表加载失败')
    }
  } catch (error) {
    console.error('加载部门失败：', error)
    ElMessage.error(error?.response?.data?.message || '部门列表加载失败')
  } finally {
    loading.value = false
  }
}

function openAddDialog() {
  editId.value = null
  form.name = ''
  form.departmentType = TYPE_DEPARTMENT
  form.parentId = null
  dialogVisible.value = true
}

function openEditDialog(row) {
  editId.value = row.id
  form.name = row.name || ''
  form.departmentType = Number(row.departmentType || TYPE_DEPARTMENT)
  form.parentId = row.parentId || null
  dialogVisible.value = true
}

/* 手机端操作下拉：成员 / 编辑 / 启停 */
function handleRowAction(command, row) {
  if (command === 'members') {
    openMemberDialog(row)
    return
  }

  if (command === 'edit') {
    openEditDialog(row)
    return
  }

  if (command === 'enable') {
    changeStatus(row, true)
    return
  }

  if (command === 'disable') {
    changeStatus(row, false)
  }

  if (command === 'delete') {
    deleteDepartmentRow(row)
  }
}

async function submitForm() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const data = {
      name: form.name.trim(),
      departmentType: Number(form.departmentType),
      parentId:
        Number(form.departmentType) === TYPE_SMALL_CLUB
          ? form.parentId
          : null
    }
    const res = editId.value
      ? await updateDepartment(editId.value, data)
      : await addDepartment(data)

    if (res?.code !== 200) {
      ElMessage.error(res?.message || '部门保存失败')
      return
    }

    ElMessage.success(editId.value ? '组织修改成功' : '组织新增成功')
    dialogVisible.value = false
    await loadDepartments()
  } catch (error) {
    console.error('保存部门失败：', error)
    ElMessage.error(error?.response?.data?.message || '部门保存失败')
  } finally {
    saving.value = false
  }
}

async function changeStatus(row, enabled) {
  const action = enabled ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(
      `确定要${action}部门“${row.name}”吗？`,
      `${action}部门`,
      { type: 'warning' }
    )
    const res = enabled
      ? await enableDepartment(row.id)
      : await disableDepartment(row.id)

    if (res?.code !== 200) {
      ElMessage.error(res?.message || `${action}部门失败`)
      return
    }

    ElMessage.success(`部门已${action}`)
    await loadDepartments()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      console.error(`${action}部门失败：`, error)
      ElMessage.error(`${action}部门失败`)
    }
  }
}

/* ========================= */
/* 删除组织 */
/* ========================= */

async function deleteDepartmentRow(row) {
  if (!row) return

  try {
    await ElMessageBox.confirm(
      `确定删除组织「${row.name}」吗？删除后该组织的所有成员身份（学生端部门身份）会一并移除，且不可恢复。`,
      '删除组织',
      {
        type: 'warning',
        confirmButtonText: '确定删除',
        cancelButtonText: '取消'
      }
    )
  } catch (error) {
    return
  }

  try {
    const res = await deleteDepartment(row.id)

    if (Number(res?.code) !== 200) {
      ElMessage.error(res?.message || '删除失败')
      return
    }

    ElMessage.success(res?.data?.message || '组织已删除')
    await loadDepartments()
  } catch (error) {
    console.error('删除组织失败：', error)
    ElMessage.error(
      error?.response?.data?.message || error?.message || '删除失败'
    )
  }
}

/* ========================= */
/* 部门成员 */
/* ========================= */

function openMemberDialog(row) {
  currentDepartment.value = row
  addForm.userId = null
  addForm.position = ''
  members.value = []
  memberDialogVisible.value = true
  loadStudents()
  loadMembers()
}

async function loadMembers() {
  if (!currentDepartment.value) return
  membersLoading.value = true
  try {
    const res = await getDepartmentMembers(currentDepartment.value.id)
    if (res?.code === 200) {
      members.value = Array.isArray(res.data) ? res.data : []
    } else {
      ElMessage.error(res?.message || '成员列表加载失败')
    }
  } catch (error) {
    console.error('加载部门成员失败：', error)
    ElMessage.error(error?.response?.data?.message || '成员列表加载失败')
  } finally {
    membersLoading.value = false
  }
}

async function loadStudents() {
  if (studentsLoaded.value) return
  studentLoading.value = true
  try {
    const res = await getAllStudents()
    if (res?.code === 200) {
      studentOptions.value = Array.isArray(res.data) ? res.data : []
      studentsLoaded.value = true
    } else {
      ElMessage.error(res?.message || '学生列表加载失败')
    }
  } catch (error) {
    console.error('加载学生列表失败：', error)
    ElMessage.error(error?.response?.data?.message || '学生列表加载失败')
  } finally {
    studentLoading.value = false
  }
}

async function submitAddMember() {
  if (!currentDepartment.value) return
  if (!addForm.userId) {
    ElMessage.warning('请选择学生')
    return
  }
  if (!addForm.position) {
    ElMessage.warning('请选择职位')
    return
  }

  adding.value = true
  try {
    const res = await addDepartmentMember(currentDepartment.value.id, {
      userId: addForm.userId,
      position: addForm.position
    })

    if (res?.code === 200) {
      ElMessage.success('成员添加成功')
      addForm.userId = null
      await loadMembers()
    } else {
      ElMessage.error(res?.message || '成员添加失败')
    }
  } catch (error) {
    console.error('添加成员失败：', error)
    ElMessage.error(error?.response?.data?.message || '成员添加失败')
  } finally {
    adding.value = false
  }
}

async function removeMember(row) {
  if (!currentDepartment.value || !row?.id) return
  try {
    await ElMessageBox.confirm(
      `确定要把“${row.realName || row.studentNo || '该学生'}”移出部门“${currentDepartment.value.name}”吗？`,
      '移出成员',
      { type: 'warning' }
    )

    const res = await removeDepartmentMember(row.id)
    if (res?.code === 200) {
      ElMessage.success('成员已移出')
      await loadMembers()
    } else {
      ElMessage.error(res?.message || '移出成员失败')
    }
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      console.error('移出成员失败：', error)
      ElMessage.error(error?.response?.data?.message || '移出成员失败')
    }
  }
}

onMounted(() => {
  syncViewport()
  window.addEventListener('resize', syncViewport)
  loadDepartments()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', syncViewport)
})
</script>

<style scoped>
.department-page { padding: 24px; }
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}
.page-header h2 { margin: 0 0 8px; color: #303133; }
.page-header p { margin: 0; color: #909399; }

.member-add {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.member-select { flex: 1; }
.position-select { width: 130px; }

.action-arrow { margin-left: 2px; }

@media (max-width: 768px) {
  .department-page { padding: 14px; }
  .page-header {
    align-items: flex-start;
    flex-wrap: wrap;
  }
  .member-add { flex-wrap: wrap; }
  .position-select { width: 100%; }
}
</style>
