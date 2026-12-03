<template>

  <div class="project-apply-page">

    <el-card
      shadow="never"
      class="page-card"
    >

      <template #header>

        <div class="card-header">

          <div class="card-title">
            {{ config.title }}
          </div>

          <div class="card-subtitle">
            {{ config.subtitle }}
          </div>

        </div>

      </template>


      <!-- =================================================
           申报表单
      ================================================== -->

      <el-form
        label-width="120px"
        class="apply-form"
      >

        <el-form-item
          v-if="config.categoryOptions && config.categoryOptions.length"
          :label="config.categoryLabel"
          required
        >

          <el-select
            v-model="form.category"
            :placeholder="'请选择' + config.categoryLabel"
            class="full"
          >

            <el-option
              v-for="item in config.categoryOptions"
              :key="item"
              :label="item"
              :value="item"
            />

          </el-select>

        </el-form-item>


        <el-form-item
          :label="config.nameLabel"
          required
        >

          <el-input
            v-model="form.name"
            :placeholder="config.namePlaceholder"
            maxlength="200"
            show-word-limit
          />

        </el-form-item>


        <el-form-item
          v-if="config.levelOptions && config.levelOptions.length"
          label="项目级别"
          required
        >

          <el-select
            v-model="form.level"
            placeholder="请选择项目级别"
            class="full"
          >

            <el-option
              v-for="item in config.levelOptions"
              :key="item"
              :label="item"
              :value="item"
            />

          </el-select>

        </el-form-item>


        <el-form-item
          v-if="config.roleOptions && config.roleOptions.length"
          :label="config.roleLabel"
          required
        >

          <el-select
            v-model="form.role"
            placeholder="请选择"
            class="full"
          >

            <el-option
              v-for="item in config.roleOptions"
              :key="item"
              :label="item"
              :value="item"
            />

            <el-option
              v-if="config.allowOtherRole"
              label="其他"
              value="OTHER"
            />

          </el-select>

          <el-input
            v-if="form.role === 'OTHER'"
            v-model="form.roleOther"
            placeholder="请填写具体角色 / 成果形式"
            class="other-input"
          />

        </el-form-item>


        <el-form-item
          :label="config.timeLabel"
          required
        >

          <el-date-picker
            v-model="form.time"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="'请选择' + config.timeLabel"
            class="full"
          />

        </el-form-item>


        <el-form-item label="是否有凭证">

          <el-radio-group v-model="form.hasEvidence">

            <el-radio :value="true">
              有凭证
            </el-radio>

            <el-radio :value="false">
              无凭证
            </el-radio>

          </el-radio-group>

        </el-form-item>


        <el-form-item
          v-if="form.hasEvidence"
          label="凭证材料"
          required
        >

          <el-upload
            action="/api/file/upload"
            :headers="uploadHeaders"
            :limit="1"
            :show-file-list="false"
            :before-upload="beforeUpload"
            :on-success="handleUploadSuccess"
            :on-error="handleUploadError"
          >

            <el-button type="primary" plain>
              选择文件
            </el-button>

            <template #tip>

              <div class="upload-tip">
                支持 PDF、JPG、PNG、Word（doc / docx），单个文件不超过 20MB
              </div>

            </template>

          </el-upload>

          <div
            v-if="form.materialFile"
            class="uploaded-file"
          >
            <el-tag type="success">
              已上传
            </el-tag>

            <el-link
              type="primary"
              @click="openMaterial(form.materialFile)"
            >
              {{ fileName(form.materialFile) }}
            </el-link>

            <el-button
              link
              type="danger"
              @click="form.materialFile = ''"
            >
              移除
            </el-button>
          </div>

        </el-form-item>


        <el-form-item
          v-else
          label="无凭证原因"
          required
        >

          <el-input
            v-model="form.reason"
            type="textarea"
            :rows="2"
            placeholder="请说明为什么没有凭证材料"
          />

        </el-form-item>


        <el-form-item label="补充说明">

          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="可填写项目简介、本人贡献等（选填）"
          />

        </el-form-item>


        <el-form-item>

          <el-button
            type="primary"
            :loading="submitting"
            @click="submitApply"
          >
            提交{{ config.typeLabel }}申报
          </el-button>

          <el-button @click="resetForm">
            重置
          </el-button>

        </el-form-item>

      </el-form>

    </el-card>


    <!-- =================================================
         我的申报记录
    ================================================== -->

    <el-card
      shadow="never"
      class="page-card records-card"
    >

      <template #header>

        <div class="card-header">

          <div class="card-title">
            我的{{ config.typeLabel }}申报记录
          </div>

          <el-button
            link
            type="primary"
            @click="loadRecords"
          >
            刷新
          </el-button>

        </div>

      </template>

      <el-table
        v-loading="loading"
        :data="records"
        border
        stripe
        size="small"
        empty-text="还没有申报记录"
      >

        <el-table-column
          prop="awardName"
          label="项目名称"
          min-width="220"
          show-overflow-tooltip
        />

        <el-table-column
          v-if="config.categoryOptions && config.categoryOptions.length"
          label="成果类型"
          width="100"
        >
          <template #default="{ row }">
            {{ categoryText(row.awardCategory) }}
          </template>
        </el-table-column>

        <el-table-column
          v-if="config.levelOptions && config.levelOptions.length"
          prop="awardLevel"
          label="级别"
          width="100"
        />

        <el-table-column
          v-if="config.roleOptions && config.roleOptions.length"
          prop="awardGrade"
          label="角色"
          width="120"
        />

        <el-table-column
          prop="awardTime"
          label="时间"
          width="120"
        />

        <el-table-column
          label="初审"
          width="100"
        >
          <template #default="{ row }">
            {{ statusText(row.preliminaryStatus, '待初审') }}
          </template>
        </el-table-column>

        <el-table-column
          label="终审"
          width="100"
        >
          <template #default="{ row }">
            {{ statusText(row.finalStatus, '待终审') }}
          </template>
        </el-table-column>

        <el-table-column
          label="状态"
          width="100"
        >
          <template #default="{ row }">

            <el-tag
              v-if="row.status === 0"
              type="warning"
            >
              待审核
            </el-tag>

            <el-tag
              v-else-if="row.status === 1"
              type="success"
            >
              已通过
            </el-tag>

            <el-tag
              v-else
              type="danger"
            >
              已驳回
            </el-tag>

          </template>
        </el-table-column>

        <el-table-column
          prop="score"
          label="加分"
          width="90"
        />

        <el-table-column
          label="提交时间"
          width="170"
        >
          <template #default="{ row }">
            {{ formatTime(row.createTime) }}
          </template>
        </el-table-column>

      </el-table>

    </el-card>

  </div>

</template>


<script setup>

import { computed, onMounted, reactive, ref, watch } from 'vue'

import { ElMessage } from 'element-plus'

import { addApply } from '@/api/apply'

import { openProtectedFile } from '@/utils/filePreview'

import request from '@/utils/request'


const props = defineProps({

  projectType: {
    type: String,
    default: 'RESEARCH',
  },

})


/* =========================================================
 * 板块配置
 * ========================================================= */

const TYPE_CONFIG = {

  RESEARCH: {
    typeLabel: '科研',
    title: '科研申报',
    subtitle: '论文 / 专利 / 软著申报，审核流程与个人证书申报一致',
    categoryLabel: '成果类型',
    categoryOptions: ['论文', '专利', '软著'],
    nameLabel: '科研项目名称',
    namePlaceholder: '如：基于深度学习的图像识别研究',
    roleLabel: '',
    roleOptions: [],
    allowOtherRole: false,
    levelOptions: [],
    timeLabel: '成果时间',
  },

  INNOVATION: {
    typeLabel: '大创',
    title: '大创项目申报',
    subtitle: '大学生创新创业训练计划项目申报，审核流程与个人证书申报一致',
    categoryLabel: '',
    categoryOptions: [],
    nameLabel: '大创项目名称',
    namePlaceholder: '如：校园智慧助农平台的设计与实现',
    roleLabel: '本人角色',
    roleOptions: ['项目负责人', '项目成员'],
    allowOtherRole: false,
    levelOptions: ['国家级', '省级', '校级'],
    timeLabel: '立项时间',
  },

}

const config = computed(
  () => TYPE_CONFIG[props.projectType] || TYPE_CONFIG.RESEARCH
)


/* =========================================================
 * 表单
 * ========================================================= */

const submitting = ref(false)

const form = reactive({

  category: '',

  name: '',

  level: '',

  role: '',

  roleOther: '',

  time: '',

  hasEvidence: true,

  materialFile: '',

  reason: '',

  description: '',

})


function resetForm() {

  form.category = ''
  form.name = ''
  form.level = ''
  form.role = ''
  form.roleOther = ''
  form.time = ''
  form.hasEvidence = true
  form.materialFile = ''
  form.reason = ''
  form.description = ''

}


/* =========================================================
 * 上传
 * ========================================================= */

const uploadHeaders = {
  Authorization: localStorage.getItem('token')
    ? 'Bearer ' + localStorage.getItem('token')
    : '',
}


const MAX_UPLOAD_SIZE = 20 * 1024 * 1024

const ALLOWED_EXTENSIONS = ['.pdf', '.jpg', '.jpeg', '.png', '.doc', '.docx']


/**
 * 上传前本地校验，避免白跑一次请求、也避免只看到笼统的错误
 */
function beforeUpload(file) {

  const name = (file?.name || '').toLowerCase()

  const extensionAllowed = ALLOWED_EXTENSIONS.some(
    (ext) => name.endsWith(ext),
  )

  if (!extensionAllowed) {

    ElMessage.error('只支持 PDF、JPG、PNG、Word（doc / docx）文件')

    return false
  }

  if (file.size > MAX_UPLOAD_SIZE) {

    ElMessage.error('文件大小不能超过 20MB，请压缩后重试')

    return false
  }

  return true
}


function handleUploadSuccess(response) {

  /*
   * 后端业务失败也会返回 HTTP 200，
   * 必须先判断 code，否则会误报“没有返回文件地址”。
   */
  if (
    response &&
    response.code !== undefined &&
    Number(response.code) !== 200
  ) {

    ElMessage.error(
      response.message || '文件上传失败，请稍后重试'
    )

    return
  }

  const fileData = response?.data || response

  if (!fileData || !fileData.url) {

    ElMessage.error('上传成功，但服务器没有返回文件地址')

    return
  }

  form.materialFile = fileData.url

  ElMessage.success('凭证上传成功')

}


function handleUploadError(error) {

  console.error('凭证上传失败：', error)

  const status = error?.status

  if (status === 401) {

    ElMessage.error('登录已失效，请重新登录')

    return
  }

  if (status === 413) {

    ElMessage.error('文件过大，请上传 20MB 以内的文件')

    return
  }

  ElMessage.error(
    error?.message
      ? '凭证上传失败：' + error.message
      : '凭证上传失败，请检查文件大小或登录状态'
  )

}


function categoryText(value) {

  if (!value) {
    return '-'
  }

  /* 历史数据可能是 A / B / C / OTHER，统一显示中文 */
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


function fileUrl(url) {

  if (!url) {
    return ''
  }

  return /^https?:\/\//.test(url) ? url : url
}


async function openMaterial(url) {

  try {

    await openProtectedFile(url)

  } catch (error) {

    console.error('打开凭证失败：', error)

    ElMessage.error('凭证打开失败，请稍后重试')

  }
}


function fileName(url) {

  if (!url) {
    return ''
  }

  const parts = url.split('/')

  return parts[parts.length - 1].split('?')[0]
}


/* =========================================================
 * 提交
 * ========================================================= */

async function submitApply() {

  if (
    config.value.categoryOptions &&
    config.value.categoryOptions.length &&
    !form.category
  ) {
    ElMessage.warning(`请选择${config.value.categoryLabel}`)
    return
  }

  if (!form.name || !form.name.trim()) {
    ElMessage.warning(`请填写${config.value.nameLabel}`)
    return
  }

  if (config.value.levelOptions && config.value.levelOptions.length && !form.level) {
    ElMessage.warning('请选择项目级别')
    return
  }

  if (
    config.value.roleOptions &&
    config.value.roleOptions.length &&
    !form.role
  ) {
    ElMessage.warning(`请选择${config.value.roleLabel}`)
    return
  }

  if (
    form.role === 'OTHER' &&
    !form.roleOther.trim()
  ) {
    ElMessage.warning('请填写具体角色')
    return
  }

  if (!form.time) {
    ElMessage.warning(`请选择${config.value.timeLabel}`)
    return
  }

  if (form.hasEvidence && !form.materialFile) {
    ElMessage.warning('有凭证时必须先上传凭证材料')
    return
  }

  if (!form.hasEvidence && !form.reason.trim()) {
    ElMessage.warning('没有凭证时必须填写原因')
    return
  }

  submitting.value = true

  try {

    const data = {
      projectType: props.projectType,

      awardCategory: form.category || '',

      awardName: form.name.trim(),

      awardLevel: form.level,

      awardGrade: form.role === 'OTHER'
        ? form.roleOther.trim()
        : form.role,

      awardGradeOther: form.role === 'OTHER'
        ? form.roleOther.trim()
        : '',

      awardTime: form.time,

      awardType: config.value.typeLabel,

      hasCertificate: form.hasEvidence ? 'YES' : 'NO',

      materialFile: form.hasEvidence ? form.materialFile : '',

      certificateReason: form.hasEvidence ? '' : form.reason.trim(),

      description: form.description.trim(),
    }

    const res = await addApply(data)

    if (Number(res?.code) === 200 || Number(res?.code) === 0) {

      ElMessage.success(
        `${config.value.title}提交成功，已进入档案部审核`
      )

      resetForm()

      await loadRecords()

      return
    }

    ElMessage.error(res?.message || res?.msg || '提交失败')

  } catch (error) {

    console.error('申报提交失败：', error)

    ElMessage.error(
      error?.response?.data?.message ||
      error?.message ||
      '申报提交失败，请稍后重试'
    )

  } finally {

    submitting.value = false

  }

}


/* =========================================================
 * 我的申报记录
 * ========================================================= */

const loading = ref(false)

const records = ref([])


async function loadRecords() {

  loading.value = true

  try {

    const res = await request.get('/scoreApply/my', {
      params: { projectType: props.projectType },
    })

    const rows = Array.isArray(res?.data) ? res.data : []

    /* 双保险：只保留当前板块的记录 */
    records.value = rows.filter(
      (item) => !item.projectType || item.projectType === props.projectType,
    )

  } catch (error) {

    console.error('加载申报记录失败：', error)

    ElMessage.error('加载申报记录失败')

  } finally {

    loading.value = false

  }

}


function statusText(value, pendingText) {

  if (value === 1) {
    return '已通过'
  }

  if (value === 2) {
    return '已驳回'
  }

  return pendingText
}


function formatTime(value) {

  if (!value) {
    return '-'
  }

  return String(value).replace('T', ' ').slice(0, 19)
}


onMounted(loadRecords)


/*
 * 科研 / 大创共用同一个页面组件。
 * 路由切换时组件会被复用，必须监听板块变化重新加载，
 * 否则会把上一个板块的记录带过来。
 */
watch(
  () => props.projectType,
  async () => {

    resetForm()

    records.value = []

    await loadRecords()

  },
)

</script>


<style scoped>

.project-apply-page {
  padding: 16px;
}

.page-card {
  border-radius: 10px;
}

.records-card {
  margin-top: 16px;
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

.apply-form {
  max-width: 720px;
}

.full {
  width: 100%;
}

.other-input {
  margin-top: 8px;
}

.upload-tip {
  font-size: 12px;
  color: #909399;
}

.uploaded-file {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  font-size: 13px;
}

@media (max-width: 820px) {

  .project-apply-page {
    padding: 10px;
  }

  .apply-form {
    max-width: 100%;
  }

}

</style>
