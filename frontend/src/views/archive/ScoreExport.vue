<template>
  <div class="score-export-page">

    <div class="page-header">

      <div>
        <h2>加减分汇总导出</h2>

        <p>
          {{
            exportMode === 'semester'
              ? '导出指定学期、指定班级的学生加减分汇总（含每条加减分明细）'
              : '导出指定学年（第一学期 + 第二学期合计）、指定班级的学年加减分汇总'
          }}
        </p>
      </div>

    </div>


    <el-card class="export-card">

      <!-- 导出类型：学期加减分 / 学年加减分 -->

      <div class="mode-switch">

        <el-radio-group v-model="exportMode">

          <el-radio-button value="semester">
            学期加减分
          </el-radio-button>

          <el-radio-button value="year">
            学年加减分
          </el-radio-button>

        </el-radio-group>

      </div>


      <el-form
        :model="form"
        label-width="90px"
        @submit.prevent
      >

        <!-- 学期（学期加减分） -->

        <el-form-item
          v-if="exportMode === 'semester'"
          label="学期"
          required
        >

          <el-select
            v-model="form.semesterId"
            :loading="semesterLoading"
            :disabled="semesterLoading"
            :placeholder="
              semesterLoading
                ? '学期加载中…'
                : '请选择学期'
            "
            :no-data-text="
              semesterLoading
                ? '加载中…'
                : '暂无学期数据'
            "
            style="width: 100%"
          >

            <el-option
              v-for="item in semesters"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />

          </el-select>

          <!-- 学期加载失败：给出明确原因与重试入口，避免下拉显示「无数据」 -->

          <div
            v-if="semesterError"
            class="semester-error"
          >

            <span>{{ semesterError }}</span>

            <el-button
              link
              type="primary"
              :loading="semesterLoading"
              @click="loadSemesters"
            >
              重新加载
            </el-button>

          </div>

        </el-form-item>


        <!-- 学年（学年加减分） -->

        <el-form-item
          v-if="exportMode === 'year'"
          label="学年"
          required
        >

          <el-select
            v-model="form.academicYear"
            :loading="yearLoading"
            :disabled="yearLoading"
            :placeholder="
              yearLoading
                ? '学年加载中…'
                : '请选择学年'
            "
            :no-data-text="
              yearLoading
                ? '加载中…'
                : '暂无学年数据'
            "
            style="width: 100%"
          >

            <el-option
              v-for="item in academicYears"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />

          </el-select>

          <div
            v-if="yearError"
            class="semester-error"
          >

            <span>{{ yearError }}</span>

            <el-button
              link
              type="primary"
              :loading="yearLoading"
              @click="loadAcademicYears"
            >
              重新加载
            </el-button>

          </div>

        </el-form-item>


        <!-- 班级 -->

        <el-form-item
          label="班级"
          required
        >

          <el-input
            v-model="form.className"
            placeholder="例如：24级7班"
            clearable
          />

        </el-form-item>


        <!-- 导出 -->

        <el-form-item>

          <el-button
            type="primary"
            :loading="loading"
            @click="handleExport"
          >
            {{
              exportMode === 'semester'
                ? '导出学期加减分'
                : '导出学年加减分'
            }}
          </el-button>

        </el-form-item>

      </el-form>


      <!-- 学期加减分说明 -->

      <div
        v-if="exportMode === 'semester'"
        class="tips"
      >

        <div>
          <strong>导出格式：</strong>
          姓名、学号、加分、减分、加减分具体情况
        </div>

        <div>
          <strong>详情格式：</strong>
          每条加减分明细使用“；”分隔，并标注所属周次
        </div>

        <div>
          <strong>周次：</strong>
          第 X 周按所选学期的开始日期推算，学期一更新，导出结果随之更新
        </div>

        <div>
          <strong>注意：</strong>
          加减分具体情况会自动换行，行高由 Excel 自动调整
        </div>

      </div>


      <!-- 学年加减分说明 -->

      <div
        v-else
        class="tips"
      >

        <div>
          <strong>表头格式：</strong>
          xx-xx学年xx级xx班学年加减分情况汇总（自动匹配学年与班级）
        </div>

        <div>
          <strong>统计范围：</strong>
          自动累加该学年第一学期与第二学期的所有正式加减分
        </div>

        <div>
          <strong>加分上限：</strong>
          学年加分最高 40 分，超过 40 分按 40 分计算
        </div>

        <div>
          <strong>减分：</strong>
          不设上限，按两个学期合计
        </div>

      </div>

    </el-card>

  </div>
</template>


<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'


// =========================================================
// 导出类型：semester（学期）/ year（学年）
// =========================================================

const exportMode = ref('semester')


// =========================================================
// 数据
// =========================================================

const semesters = ref([])

const academicYears = ref([])

const loading = ref(false)

/*
 * 学期列表的加载态与错误态：
 *
 * 未就绪时不能把下拉渲染成「无数据」，
 * 否则用户会以为系统没有学期。
 */

const semesterLoading = ref(false)

const semesterError = ref('')

const yearLoading = ref(false)

const yearError = ref('')


const form = reactive({

  semesterId: null,

  academicYear: '',

  className: ''

})


// =========================================================
// 获取学期
// =========================================================

const loadSemesters = async () => {

  if (semesterLoading.value) {

    return

  }

  semesterLoading.value = true

  semesterError.value = ''

  try {


    const res =
      await request.get(
        '/scoreExport/semesters'
      )


    /*
     * 兼容两种情况：
     *
     * 情况1：res.data = { code, data }
     * 情况2：res = { code, data }
     */

    const result =
      res?.data?.code !== undefined
        ? res.data
        : res


    if (
      result?.code === 200
      || result?.code === 0
    ) {

      semesters.value =
        result.data || []


      /*
       * 默认选中当前学期（status === 1），
       * 没有当前学期时取列表中第一个
       * （后端已按开始日期倒序返回）。
       */

      if (
        !form.semesterId
        && semesters.value.length > 0
      ) {

        const current =
          semesters.value.find(
            item => Number(item.status) === 1
          )


        form.semesterId =
          current
            ? current.id
            : semesters.value[0].id

      }


      if (
        semesters.value.length === 0
      ) {

        semesterError.value =
          '系统暂时没有学期数据，请先在「学期管理」中创建学期'

      }

    } else {

      semesterError.value =
        result?.message
        || result?.msg
        || '获取学期失败'

      console.error(
        '获取学期失败，后端返回：',
        result
      )

    }

  } catch (error) {

    console.error(
      '获取学期请求异常：',
      error
    )


    /*
     * 尽可能显示后端真正返回的错误
     */

    semesterError.value =
      error?.response?.data?.message
      || error?.response?.data?.msg
      || error?.message
      || '获取学期失败'

  } finally {

    semesterLoading.value = false

  }

}


// =========================================================
// 获取学年列表
// =========================================================

const loadAcademicYears = async () => {

  if (yearLoading.value) {

    return

  }

  yearLoading.value = true

  yearError.value = ''

  try {

    const res =
      await request.get(
        '/scoreExport/academic-years'
      )


    const result =
      res?.data?.code !== undefined
        ? res.data
        : res


    if (
      result?.code === 200
      || result?.code === 0
    ) {

      const list =
        result.data || []


      academicYears.value =
        list.map(item => {

          if (typeof item === 'string') {

            const parts = item.split('-')

            const label =
              parts.length === 2
                ? `${parts[0].slice(-2)}-${parts[1].slice(-2)}学年`
                : item

            return {
              value: item,
              label
            }
          }

          return item

        })


      if (
        !form.academicYear
        && academicYears.value.length > 0
      ) {

        form.academicYear =
          academicYears.value[0].value

      }


      if (
        academicYears.value.length === 0
      ) {

        yearError.value =
          '系统暂时没有可导出的学年数据，请先在「学期管理」中创建学期'

      }

    } else {

      yearError.value =
        result?.message
        || result?.msg
        || '获取学年失败'

      console.error(
        '获取学年失败，后端返回：',
        result
      )

    }

  } catch (error) {

    console.error(
      '获取学年请求异常：',
      error
    )

    yearError.value =
      error?.response?.data?.message
      || error?.response?.data?.msg
      || error?.message
      || '获取学年失败'

  } finally {

    yearLoading.value = false

  }

}


// =========================================================
// 下载 Blob
// =========================================================

function downloadBlob(response, fileName) {

  const blob =
    new Blob(
      [response.data || response],
      {
        type:
          'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
      }
    )


  const url =
    window.URL.createObjectURL(
      blob
    )


  const link =
    document.createElement(
      'a'
    )


  link.href = url

  link.download = fileName


  document.body.appendChild(
    link
  )


  link.click()


  document.body.removeChild(
    link
  )


  window.URL.revokeObjectURL(
    url
  )

}


// =========================================================
// 导出 Excel
// =========================================================

const handleExport = async () => {

  if (
    !form.className
    || !form.className.trim()
  ) {

    ElMessage.warning(
      '请输入班级'
    )

    return

  }


  const className =
    form.className.trim()


  if (exportMode.value === 'semester') {

    if (!form.semesterId) {

      ElMessage.warning(
        '请选择学期'
      )

      return

    }

  } else {

    if (!form.academicYear) {

      ElMessage.warning(
        '请选择学年'
      )

      return

    }

  }


  loading.value = true


  try {

    if (exportMode.value === 'semester') {

      const response =
        await request.get(
          '/scoreExport/department',
          {

            params: {

              semesterId:
                form.semesterId,

              className

            },

            responseType:
              'blob'

          }
        )


      downloadBlob(
        response,
        `${className}加减分情况汇总.xlsx`
      )

    } else {

      const response =
        await request.get(
          '/scoreExport/academic-year',
          {

            params: {

              academicYear:
                form.academicYear,

              className

            },

            responseType:
              'blob'

          }
        )


      const selectedYear =
        academicYears.value.find(
          item => item.value === form.academicYear
        )


      const yearLabel =
        selectedYear?.label
        || `${String(form.academicYear).split('-').map(part => part.slice(-2)).join('-')}学年`


      downloadBlob(
        response,
        `${className}${yearLabel}加减分.xlsx`
      )

    }


    ElMessage.success(
      'Excel 导出成功'
    )


  } catch (error) {

    console.error(
      'Excel 导出失败：',
      error
    )


    ElMessage.error(
      'Excel 导出失败'
    )

  } finally {

    loading.value = false

  }

}


// =========================================================
// 页面加载
// =========================================================

onMounted(() => {

  loadSemesters()

  loadAcademicYears()

})
</script>


<style scoped>

.score-export-page {

  padding: 24px;

  background: #f5f7fa;

  min-height: calc(100vh - 120px);

}


.page-header {

  margin-bottom: 20px;

}


.page-header h2 {

  margin: 0 0 8px;

  font-size: 26px;

  color: #303133;

}


.page-header p {

  margin: 0;

  color: #909399;

  font-size: 14px;

}


.export-card {

  max-width: 700px;

  border-radius: 12px;

}


.mode-switch {

  margin-bottom: 22px;

}


.semester-error {

  display: flex;

  align-items: center;

  gap: 4px;

  margin-top: 6px;

  font-size: 13px;

  line-height: 1.5;

  color: #f56c6c;

}


.tips {

  margin-top: 25px;

  padding: 16px;

  background: #f4f8ff;

  border-radius: 8px;

  color: #606266;

  line-height: 2;

}


.tips strong {

  color: #303133;

}

</style>
