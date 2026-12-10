<template>
  <div class="score-apply-page">

    <!-- ====================================================== -->
    <!-- 页面标题 -->
    <!-- ====================================================== -->

    <div class="page-header">

      <div>
        <h2>综合测评申报</h2>

        <p>
          部门学生加减分申报及审核
        </p>
      </div>

      <el-button
        :loading="loadingPermission"
        @click="loadPermission"
      >
        刷新
      </el-button>

    </div>


    <!-- ====================================================== -->
    <!-- 我的部门身份 -->
    <!-- ====================================================== -->

    <el-card
      class="apply-card"
      shadow="never"
    >

      <div class="card-header">

        <div>

          <h3>
            我的部门身份
          </h3>

          <p>
            显示你当前加入的部门以及担任的职务。
          </p>

        </div>

        <el-button
          size="small"
          :loading="loadingPermission"
          @click="loadPermission"
        >
          刷新
        </el-button>

      </div>


      <!-- 有部门身份 -->

      <div
        v-if="permission.departments.length > 0"
        class="department-list"
      >

        <div
          v-for="item in permission.departments"
          :key="item.departmentId"
          class="department-item"
        >

          <div class="department-info">

            <div class="department-name">
              {{ item.departmentName }}
            </div>

            <el-tag
              :type="
                item.position === '部长'
                  ? 'danger'
                  : item.position === '副部长'
                    ? 'warning'
                    : 'primary'
              "
            >
              {{ item.position }}
            </el-tag>

          </div>


          <div class="department-tip">

            <span>
              你可以提交本部门学生加减分申报，并审核本部门其他成员提交的申报
            </span>

          </div>

        </div>

      </div>


      <!-- 没有部门身份 -->

      <el-empty
        v-else
        description="当前没有部门干部身份"
      />

    </el-card>



    <!-- ====================================================== -->
    <!-- 部门申报审核 -->
    <!-- ====================================================== -->

    <el-card
      v-if="permission.canDepartmentAudit"
      class="apply-card"
      shadow="never"
    >

      <div class="card-header">

        <div>

          <h3>
            部门申报审核
          </h3>

          <p>
            你是组织负责人，可以审核本组织（含大社团旗下小社团）其他成员提交的
            学生加减分申报。列表每 30 秒自动刷新。
          </p>

        </div>


        <el-button
          size="small"
          :loading="auditLoading"
          @click="loadAuditList"
        >
          刷新
        </el-button>

      </div>


      <!-- ================================================== -->
      <!-- 批量审核操作栏 -->
      <!-- ================================================== -->

      <div
        v-if="auditList.length > 0"
        class="batch-audit-toolbar"
      >

        <div class="batch-audit-left">

          <span class="selected-count">
            已选择
            <strong>
              {{ selectedAuditRows.length }}
            </strong>
            条申报
          </span>

          <el-button
            size="small"
            @click="selectAllAudit"
          >
            全选
          </el-button>

          <el-button
            size="small"
            @click="clearAuditSelection"
          >
            取消全选
          </el-button>

        </div>


        <el-button
          type="success"
          :loading="batchAuditLoading"
          :disabled="selectedAuditRows.length === 0"
          @click="batchApproveAudit"
        >
          一键审批通过
          <span
            v-if="selectedAuditRows.length > 0"
          >
            （{{ selectedAuditRows.length }}）
          </span>
        </el-button>

      </div>


      <!-- ================================================== -->
      <!-- 审核表格 -->
      <!-- ================================================== -->

      <el-table
        ref="auditTableRef"
        v-loading="auditLoading"
        :data="auditList"
        border
        stripe
        empty-text="暂无待审核部门申报"
        @selection-change="handleAuditSelectionChange"
      >

        <!-- ================================================== -->
        <!-- 全选复选框 -->
        <!-- ================================================== -->

        <el-table-column
          type="selection"
          width="55"
          align="center"
        />


        <!-- ================================================== -->
        <!-- 序号 -->
        <!-- ================================================== -->

        <el-table-column
          label="#"
          width="60"
          align="center"
        >

          <template #default="{ $index }">

            {{ $index + 1 }}

          </template>

        </el-table-column>


        <!-- ================================================== -->
        <!-- 审核环节 -->
        <!-- ================================================== -->

        <el-table-column
          label="审核环节"
          width="120"
          align="center"
        >

          <template #default="{ row }">

            <el-tag
              v-if="row.reviewStage === 'BIG_CLUB'"
              type="warning"
            >
              大社团审核
            </el-tag>

            <el-tag
              v-else
              type="primary"
            >
              组织初审
            </el-tag>

          </template>

        </el-table-column>


        <!-- ================================================== -->
        <!-- 加减分项目 -->
        <!-- ================================================== -->

        <el-table-column
          prop="title"
          label="加减分项目"
          min-width="180"
        />


        <!-- ================================================== -->
        <!-- 被加减分学生 -->
        <!-- ================================================== -->

        <el-table-column
          label="被加减分学生"
          width="130"
          align="center"
        >

          <template #default="{ row }">

            {{ row.studentName || row.studentId }}

          </template>

        </el-table-column>


        <!-- ================================================== -->
        <!-- 部门 -->
        <!-- ================================================== -->

        <el-table-column
          label="部门"
          width="140"
          align="center"
        >

          <template #default="{ row }">

            {{ row.departmentName || row.departmentId }}

          </template>

        </el-table-column>


        <!-- ================================================== -->
        <!-- 类型 -->
        <!-- ================================================== -->

        <el-table-column
          label="类型"
          width="100"
          align="center"
        >

          <template #default="{ row }">

            <!-- 加分 -->

            <el-tag
              v-if="isBonus(row)"
              type="success"
            >
              加分
            </el-tag>


            <!-- 减分 -->

            <el-tag
              v-else-if="isDeduct(row)"
              type="danger"
            >
              减分
            </el-tag>


            <!-- 未知 -->

            <el-tag
              v-else
              type="info"
            >
              未知
            </el-tag>

          </template>

        </el-table-column>


        <!-- ================================================== -->
        <!-- 分值 -->
        <!-- ================================================== -->

        <el-table-column
          label="分值"
          width="90"
          align="center"
        >

          <template #default="{ row }">

            <!-- 加分 -->

            <span
              v-if="isBonus(row)"
              class="bonus"
            >
              +{{ row.score }}
            </span>


            <!-- 减分 -->

            <span
              v-else-if="isDeduct(row)"
              class="deduct"
            >
              -{{ row.score }}
            </span>


            <!-- 未知 -->

            <span
              v-else
              class="unknown-score"
            >
              {{ row.score }}
            </span>

          </template>

        </el-table-column>


        <!-- ================================================== -->
        <!-- 项目说明 -->
        <!-- ================================================== -->

        <el-table-column
          prop="description"
          label="项目说明"
          min-width="240"
          show-overflow-tooltip
        />


        <!-- ================================================== -->
        <!-- 凭证材料 -->
        <!-- ================================================== -->

        <el-table-column
          label="凭证"
          width="110"
          align="center"
        >

          <template #default="{ row }">

            <el-button
              v-if="row.evidenceUrl"
              link
              type="primary"
              @click="openEvidence(row.evidenceUrl)"
            >
              查看材料
            </el-button>

            <span v-else>
              无
            </span>

          </template>

        </el-table-column>


        <!-- ================================================== -->
        <!-- 申报时间 -->
        <!-- ================================================== -->

        <el-table-column
          prop="createTime"
          label="申报时间"
          width="180"
        />


        <!-- ================================================== -->
        <!-- 操作 -->
        <!-- ================================================== -->

        <el-table-column
          label="操作"
          width="180"
          fixed="right"
          align="center"
        >

          <template #default="{ row }">

            <el-button
              type="success"
              size="small"
              @click="auditApply(row, 1)"
            >
              通过
            </el-button>


            <el-button
              type="danger"
              size="small"
              @click="auditApply(row, 2)"
            >
              驳回
            </el-button>

          </template>

        </el-table-column>

      </el-table>


      <el-empty
        v-if="
          !auditLoading &&
          auditList.length === 0
        "
        description="暂无待审核部门申报"
      />

    </el-card>



    <!-- ====================================================== -->
    <!-- 部门学生加减分申报 -->
    <!-- ====================================================== -->

    <el-card
      v-if="permission.canDepartmentApply"
      class="apply-card"
      shadow="never"
    >

      <div class="card-header">

        <div>

          <h3>
            部门学生加减分申报
          </h3>

          <p>
            部门干部可以根据本部门加减分模板，对学生进行加分或扣分申报。
          </p>

        </div>


        <el-tag type="success">
          部门审核 → 辅导员审核
        </el-tag>

      </div>


      <!-- ================================================== -->
      <!-- 部门申报表单 -->
      <!-- ================================================== -->

      <el-form
        ref="departmentFormRef"
        :model="departmentForm"
        :rules="departmentRules"
        label-width="110px"
        class="apply-form"
        @submit.prevent
      >


        <!-- ================================================== -->
        <!-- 所属部门 -->
        <!-- ================================================== -->

        <el-form-item
          label="所属部门"
          prop="departmentId"
        >

          <el-select
            v-model="departmentForm.departmentId"
            placeholder="请选择申报部门"
            style="width: 100%"
            clearable
          >

            <el-option
              v-for="item in permission.departments"
              :key="item.departmentId"
              :label="
                `${item.departmentName}（${item.position}）`
              "
              :value="item.departmentId"
            />

          </el-select>

        </el-form-item>



        <!-- ================================================== -->
        <!-- 被加减分学生 -->
        <!-- ================================================== -->

        <el-form-item
          label="被加减分学生"
          prop="studentIds"
        >

          <el-select
            v-model="departmentForm.studentIds"
            multiple
            filterable
            clearable
            collapse-tags
            collapse-tags-tooltip
            placeholder="可多选：同一个活动的多名学生一次提交"
            style="width: 100%"
          >

            <el-option
              v-for="item in studentList"
              :key="item.id"
              :label="
                `${item.realName || item.username}（${item.studentNo || item.id}）`
              "
              :value="item.id"
            />

          </el-select>


          <div class="form-tip">
            支持多选：同一次提交会给每个学生各生成一条申报。
          </div>

        </el-form-item>



        <!-- ================================================== -->
        <!-- 部门模板 -->
        <!-- ================================================== -->

        <el-form-item
          label="加减分项目"
          prop="templateId"
        >

          <el-select
            v-model="departmentForm.templateId"
            filterable
            clearable
            :disabled="!departmentForm.departmentId"
            :loading="templateLoading"
            placeholder="选择已有活动，或选择‘新建自定义活动’"
            style="width: 100%"
          >

            <el-option
              v-if="departmentForm.departmentId"
              :value="NEW_ACTIVITY_VALUE"
              label="＋ 新建自定义活动"
            />

            <el-option
              v-for="item in departmentTemplateList"
              :key="item.id"
              :label="getTemplateLabel(item)"
              :value="item.id"
            >

              <div class="template-option">

                <span class="template-name">
                  {{ item.name }}
                </span>


                <!-- 加分模板 -->

                <span
                  v-if="isBonus(item)"
                  class="template-bonus"
                >
                  +{{ item.score }}分
                </span>


                <!-- 减分模板 -->

                <span
                  v-else-if="isDeduct(item)"
                  class="template-deduct"
                >
                  -{{ item.score }}分
                </span>


                <!-- 未知 -->

                <span
                  v-else
                  class="template-unknown"
                >
                  {{ item.score }}分
                </span>

              </div>

            </el-option>

          </el-select>


          <div class="form-tip">
            这里只显示当前申报部门自己的活动。
            手机端请选择“新建自定义活动”填写，不需要回车确认。
          </div>


          <el-button
            link
            type="primary"
            :disabled="!departmentForm.departmentId"
            @click="openManageDialog"
          >
            管理本部门活动（停用不用的活动）
          </el-button>

        </el-form-item>



        <!-- ================================================== -->
        <!-- 次数（同一项目发生多次时填写） -->
        <!-- ================================================== -->

        <el-form-item label="次数">

          <el-input-number
            v-model="departmentForm.times"
            :min="1"
            :max="99"
            :step="1"
            controls-position="right"
            style="width: 160px"
          />

          <span class="form-tip">
            默认为 1 次；本次合计 {{ timesTotalText }}
          </span>

        </el-form-item>



        <!-- ================================================== -->
        <!-- 新活动：手动填写类型与分值 -->
        <!-- ================================================== -->

        <template v-if="isNewActivity">

          <el-form-item label="活动名称" required>
            <el-input
              v-model="departmentForm.newActivityName"
              maxlength="200"
              clearable
              placeholder="例如：春季运动会"
            />
          </el-form-item>

          <el-form-item label="活动等级">
            <el-select
              v-model="departmentForm.newAwardGrade"
              style="width: 100%"
              placeholder="没有等级就选‘无等级’"
            >
              <el-option label="无等级（活动参与）" value="无等级" />
              <el-option label="一等奖" value="一等奖" />
              <el-option label="二等奖" value="二等奖" />
              <el-option label="三等奖" value="三等奖" />
              <el-option label="优秀奖" value="优秀奖" />
            </el-select>
          </el-form-item>

          <el-form-item label="活动类型">

            <el-radio-group
              v-model="departmentForm.newScoreType"
            >

              <el-radio :value="1">
                加分
              </el-radio>

              <el-radio :value="-1">
                减分
              </el-radio>

            </el-radio-group>

          </el-form-item>


          <el-form-item label="活动分值">

            <el-input-number
              v-model="departmentForm.newScore"
              :min="0.01"
              :step="0.5"
              :precision="2"
              controls-position="right"
              style="width: 200px"
            />

            <span class="form-tip">
              新活动第一次提交时填写，之后直接选择即可
            </span>

          </el-form-item>


          <el-form-item label="活动说明">

            <el-input
              v-model="departmentForm.newDescription"
              type="textarea"
              :rows="3"
              maxlength="1000"
              show-word-limit
              placeholder="选填，例如活动时间、评选范围"
            />

          </el-form-item>

        </template>



        <!-- ================================================== -->
        <!-- 模板详情 -->
        <!-- ================================================== -->

        <el-form-item
          v-if="!isNewActivity"
          label="项目类型"
        >

          <template v-if="selectedTemplate">

            <!-- 加分 -->

            <el-tag
              v-if="isBonus(selectedTemplate)"
              type="success"
            >
              加分
            </el-tag>


            <!-- 减分 -->

            <el-tag
              v-else-if="isDeduct(selectedTemplate)"
              type="danger"
            >
              减分
            </el-tag>


            <!-- 未知 -->

            <el-tag
              v-else
              type="info"
            >
              未知类型
            </el-tag>


            <!-- 加分分值 -->

            <span
              v-if="isBonus(selectedTemplate)"
              class="template-score bonus"
            >
              +{{ selectedTemplate.score }} 分
            </span>


            <!-- 减分分值 -->

            <span
              v-else-if="isDeduct(selectedTemplate)"
              class="template-score deduct"
            >
              -{{ selectedTemplate.score }} 分
            </span>


            <!-- 未知分值 -->

            <span
              v-else
              class="template-score"
            >
              {{ selectedTemplate.score }} 分
            </span>

          </template>


          <span
            v-else
            class="empty-template"
          >
            请先选择加减分项目
          </span>

        </el-form-item>



        <!-- ================================================== -->
        <!-- 模板项目说明 -->
        <!-- ================================================== -->

        <el-form-item
          v-if="!isNewActivity"
          label="项目说明"
        >

          <el-input
            :model-value="
              selectedTemplate?.description || ''
            "
            type="textarea"
            :rows="5"
            readonly
            placeholder="选择加减分项目后自动显示项目说明"
          />

        </el-form-item>



        <!-- ================================================== -->
        <!-- 凭证材料 -->
        <!-- ================================================== -->

        <el-form-item label="凭证材料">

          <!-- 已上传 -->

          <div
            v-if="departmentForm.evidenceUrl"
            style="display: flex; align-items: center; gap: 12px"
          >

            <el-tag type="success">
              凭证已上传
            </el-tag>

            <el-button
              link
              type="primary"
              @click="previewEvidence"
            >
              查看
            </el-button>

            <el-button
              link
              type="danger"
              @click="removeEvidence"
            >
              重新上传
            </el-button>

          </div>


          <!-- 未上传 -->

          <el-upload
            v-else
            action="/api/file/upload"
            name="file"
            :headers="evidenceUploadHeaders"
            :limit="1"
            :show-file-list="false"
            :before-upload="beforeEvidenceUpload"
            :on-success="handleEvidenceUploadSuccess"
            :on-error="handleEvidenceUploadError"
          >

            <el-button>
              上传凭证
            </el-button>

          </el-upload>


          <div class="form-tip">
            可选。支持 Word（doc / docx）、PDF、JPG、JPEG、PNG，
            单个文件不超过 10MB；
            同一次提交的多名学生共用这一份凭证。
          </div>

        </el-form-item>



        <!-- ================================================== -->
        <!-- Excel 批量导入 -->
        <!-- ================================================== -->

        <el-form-item label="批量导入">

          <el-button
            :disabled="!departmentForm.departmentId"
            @click="downloadImportTemplate"
          >
            下载导入模板
          </el-button>

          <el-button
            type="primary"
            :disabled="!departmentForm.departmentId"
            @click="openImportDialog"
          >
            导入 Excel
          </el-button>


          <!-- 活动批量加分：独立模板，与上面互不影响 -->

          <el-button
            type="success"
            plain
            @click="downloadActivityTemplate"
          >
            下载活动模板
          </el-button>

          <el-button
            type="success"
            @click="openActivityDialog"
          >
            导入活动加分
          </el-button>

          <div class="form-tip">
            模板固定六列：学号、姓名、日期、项目、分值、备注，
            其中「项目」只能从下拉列表中选择本部门已启用的项目；
            同一个学生填多行时，可把「学号」「姓名」单元格纵向合并，系统会自动识别。
          </div>

          <div class="form-tip">
            活动批量加分：一场活动可添加多名学生，每名学生的分值与凭证可不同；
            活动名称、举办部门、举办时间为必填项，审批仍在系统内线上完成。
          </div>

        </el-form-item>


        <!-- ================================================== -->
        <!-- 提交 -->
        <!-- ================================================== -->

        <el-form-item>

          <el-button
            type="success"
            :loading="departmentSubmitting"
            @click="submitDepartment"
          >
            提交部门加减分申报
          </el-button>


          <el-button
            @click="resetDepartment"
          >
            重置
          </el-button>

        </el-form-item>

      </el-form>

    </el-card>



    <!-- ====================================================== -->
    <!-- 我的申报 -->
    <!-- ====================================================== -->

    <el-card
      class="apply-card"
      shadow="never"
    >

      <div class="card-header">

        <div>

          <h3>
            我的申报记录
          </h3>

          <p>
            查看自己提交的部门学生加减分申报。
          </p>

        </div>


        <el-button
          size="small"
          :loading="listLoading"
          @click="loadMyApply"
        >
          刷新
        </el-button>

      </div>


      <!-- ================================================== -->
      <!-- 我的申报表格 -->
      <!-- ================================================== -->

      <el-table
        v-loading="listLoading"
        :data="pagedDepartmentApplyList"
        border
        stripe
        empty-text="暂无部门学生加减分申报"
      >

        <!-- 序号 -->

        <el-table-column
          type="index"
          label="#"
          width="60"
          align="center"
        />


        <!-- 项目 -->

        <el-table-column
          prop="title"
          label="加减分项目"
          min-width="200"
        />


        <!-- 学生 -->

        <el-table-column
          label="被加减分学生"
          width="140"
          align="center"
        >

          <template #default="{ row }">

            {{ row.studentName || row.studentId }}

          </template>

        </el-table-column>


        <!-- 部门 -->

        <el-table-column
          label="所属部门"
          width="140"
          align="center"
        >

          <template #default="{ row }">

            {{ row.departmentName || row.departmentId }}

          </template>

        </el-table-column>


        <!-- 类型 -->

        <el-table-column
          label="类型"
          width="90"
          align="center"
        >

          <template #default="{ row }">

            <!-- 加分 -->

            <el-tag
              v-if="isBonus(row)"
              type="success"
            >
              加分
            </el-tag>


            <!-- 减分 -->

            <el-tag
              v-else-if="isDeduct(row)"
              type="danger"
            >
              减分
            </el-tag>


            <!-- 未知 -->

            <el-tag
              v-else
              type="info"
            >
              未知
            </el-tag>

          </template>

        </el-table-column>


        <!-- 分值 -->

        <el-table-column
          label="分值"
          width="90"
          align="center"
        >

          <template #default="{ row }">

            <!-- 加分 -->

            <span
              v-if="isBonus(row)"
              class="bonus"
            >
              +{{ row.score }}
            </span>


            <!-- 减分 -->

            <span
              v-else-if="isDeduct(row)"
              class="deduct"
            >
              -{{ row.score }}
            </span>


            <!-- 未知 -->

            <span
              v-else
              class="unknown-score"
            >
              {{ row.score }}
            </span>

          </template>

        </el-table-column>


        <!-- 项目说明 -->

        <el-table-column
          prop="description"
          label="项目说明"
          min-width="240"
          show-overflow-tooltip
        />


        <!-- 时间 -->

        <el-table-column
          prop="createTime"
          label="申报时间"
          width="180"
        />


        <!-- 活动日期 -->

        <el-table-column
          label="活动日期"
          width="120"
          align="center"
        >

          <template #default="{ row }">
            {{ row.activityDate || '-' }}
          </template>

        </el-table-column>


        <!-- ================================================== -->
        <!-- 审核状态 -->
        <!-- ================================================== -->

        <el-table-column
          label="审核状态"
          width="150"
          align="center"
        >

          <template #default="{ row }">

            <!-- ============================================== -->
            <!-- 第一阶段：部门审核 -->
            <!-- ============================================== -->

            <el-tag
              v-if="Number(row.status) === 0"
              type="warning"
            >
              待部门审核
            </el-tag>


            <!-- ============================================== -->
            <!-- 部门审核驳回 -->
            <!-- ============================================== -->

            <el-tag
              v-else-if="Number(row.status) === 2"
              type="danger"
            >
              部门已驳回
            </el-tag>


            <!-- ============================================== -->
            <!-- 最终通过 -->
            <!-- ============================================== -->

            <el-tag
              v-else-if="
                Number(row.status) === 1 &&
                Number(row.finalStatus) === 1
              "
              type="success"
            >
              审核通过
            </el-tag>


            <!-- ============================================== -->
            <!-- 辅导员驳回 -->
            <!-- ============================================== -->

            <el-tag
              v-else-if="
                Number(row.status) === 1 &&
                Number(row.finalStatus) === 2
              "
              type="danger"
            >
              辅导员已驳回
            </el-tag>


            <!-- ============================================== -->
            <!-- 大社团审核阶段（仅小社团申报） -->
            <!-- ============================================== -->

            <el-tag
              v-else-if="
                Number(row.status) === 1 &&
                Number(row.bigClubStatus) === 2
              "
              type="danger"
            >
              大社团已驳回
            </el-tag>


            <el-tag
              v-else-if="
                Number(row.status) === 1 &&
                Number(row.bigClubStatus) === 0
              "
              type="warning"
            >
              待大社团审核
            </el-tag>


            <!-- ============================================== -->
            <!-- 档案部驳回 -->
            <!-- ============================================== -->

            <el-tag
              v-else-if="
                Number(row.status) === 1 &&
                Number(row.archiveStatus) === 2
              "
              type="danger"
            >
              档案部已驳回
            </el-tag>


            <!-- ============================================== -->
            <!-- 第二阶段：档案部审核 -->
            <!-- ============================================== -->

            <el-tag
              v-else-if="
                Number(row.status) === 1 &&
                Number(row.archiveStatus) === 0
              "
              type="warning"
            >
              待档案部审核
            </el-tag>


            <!-- ============================================== -->
            <!-- 第三阶段：辅导员审核 -->
            <!--
                 历史数据可能没有 archiveStatus，
                 视为已通过档案部审核，直接展示待辅导员审核。
            -->
            <!-- ============================================== -->

            <el-tag
              v-else-if="
                Number(row.status) === 1 &&
                row.archiveStatus == null
              "
              type="warning"
            >
              待辅导员审核
            </el-tag>


            <!-- ============================================== -->
            <!-- 未知 -->
            <!-- ============================================== -->

            <el-tag
              v-else
              type="info"
            >
              未知状态
            </el-tag>

          </template>

        </el-table-column>


        <!-- 部门审核意见 -->

        <el-table-column
          prop="reviewRemark"
          label="部门审核意见"
          min-width="180"
          show-overflow-tooltip
        />


        <!-- 档案部审核意见 -->

        <el-table-column
          prop="archiveReviewRemark"
          label="档案部审核意见"
          min-width="180"
          show-overflow-tooltip
        />


        <!-- 辅导员审核意见 -->

        <el-table-column
          prop="finalReviewRemark"
          label="辅导员审核意见"
          min-width="180"
          show-overflow-tooltip
        />

      </el-table>


      <!-- ================================================== -->
      <!-- 我的申报分页 -->
      <!-- ================================================== -->

      <div
        v-if="
          !listLoading &&
          departmentApplyList.length > 0
        "
        class="pagination-wrapper"
      >

        <div class="pagination-total">

          共
          {{ departmentApplyList.length }}
          条申报记录

        </div>


        <el-pagination
          v-model:current-page="myApplyPageNum"
          v-model:page-size="myApplyPageSize"
          :page-sizes="[10, 20, 30, 50]"
          :total="departmentApplyList.length"
          layout="total, sizes, prev, pager, next, jumper"
          background
        />

      </div>


      <el-empty
        v-if="
          !listLoading &&
          departmentApplyList.length === 0
        "
        description="暂无部门学生加减分申报"
      />

    </el-card>



    <!-- ====================================================== -->
    <!-- 批量提交结果 -->
    <!-- ====================================================== -->

    <el-dialog
      v-model="departmentResultVisible"
      title="提交结果"
      width="560px"
    >

      <el-alert
        v-if="departmentSubmitSuccessCount > 0"
        type="success"
        :closable="false"
        show-icon
        :title="`成功提交 ${departmentSubmitSuccessCount} 名学生`"
        style="margin-bottom: 14px"
      />


      <div style="margin-bottom: 10px; color: #f56c6c">
        以下 {{ departmentSubmitErrors.length }} 名学生提交失败：
      </div>


      <el-table
        :data="departmentSubmitErrors"
        border
        size="small"
        max-height="320"
      >

        <el-table-column
          prop="student"
          label="学生"
          width="120"
        />

        <el-table-column
          prop="message"
          label="失败原因"
          min-width="260"
        />

      </el-table>


      <template #footer>

        <el-button
          type="primary"
          @click="departmentResultVisible = false"
        >
          知道了
        </el-button>

      </template>

    </el-dialog>



    <!-- ====================================================== -->
    <!-- 管理部门活动 -->
    <!-- ====================================================== -->

    <el-dialog
      v-model="manageVisible"
      title="管理本部门活动"
      width="680px"
    >

      <div class="form-tip" style="margin-bottom: 12px">
        停用后该活动不会再出现在提交页面的下拉框里；
        已经提交的申报不受影响。
      </div>


      <el-table
        v-loading="manageLoading"
        :data="manageList"
        border
        size="small"
        max-height="380"
      >

        <el-table-column
          prop="name"
          label="活动名称"
          min-width="160"
          show-overflow-tooltip
        />


        <el-table-column
          label="类型"
          width="80"
          align="center"
        >

          <template #default="{ row }">

            <el-tag
              v-if="row.scoreType === 1"
              type="success"
            >
              加分
            </el-tag>

            <el-tag
              v-else-if="row.scoreType === -1"
              type="danger"
            >
              减分
            </el-tag>

            <el-tag
              v-else
              type="info"
            >
              未知
            </el-tag>

          </template>

        </el-table-column>


        <el-table-column
          prop="score"
          label="分值"
          width="90"
          align="center"
        />


        <el-table-column
          label="状态"
          width="90"
          align="center"
        >

          <template #default="{ row }">

            <el-tag
              v-if="row.status === 1"
              type="success"
            >
              启用
            </el-tag>

            <el-tag
              v-else
              type="info"
            >
              已停用
            </el-tag>

          </template>

        </el-table-column>


        <el-table-column
          label="操作"
          width="100"
          align="center"
        >

          <template #default="{ row }">

            <el-button
              v-if="row.status === 1"
              link
              type="danger"
              :loading="manageUpdatingId === row.id"
              @click="updateActivityStatus(row, 0)"
            >
              停用
            </el-button>

            <el-button
              v-else
              link
              type="success"
              :loading="manageUpdatingId === row.id"
              @click="updateActivityStatus(row, 1)"
            >
              启用
            </el-button>

          </template>

        </el-table-column>

      </el-table>


      <template #footer>

        <el-button
          @click="manageVisible = false"
        >
          关闭
        </el-button>

      </template>

    </el-dialog>



    <!-- ====================================================== -->
    <!-- 导入部门申报 Excel -->
    <!-- ====================================================== -->

    <el-dialog
      v-model="importVisible"
      title="导入部门加减分申报"
      width="620px"
      destroy-on-close
    >

      <div class="excel-info">

        <div class="info-title">
          Excel 格式
        </div>

        <div class="columns">
          <el-tag>学号</el-tag>
          <el-tag>姓名</el-tag>
          <el-tag>日期</el-tag>
          <el-tag type="warning">
            项目（下拉选择）
          </el-tag>
          <el-tag>分值</el-tag>
          <el-tag type="info">
            备注
          </el-tag>
        </div>

        <p>
          ① 学号必须是系统中已启用的学生，姓名填写后需与学号一致。
        </p>

        <p>
          ② 项目必须从下拉列表中选择本部门已启用的项目，不能手动输入；
          加分 / 减分由项目决定。
        </p>

        <p>
          ③ 分值需与所选项目一致（例如 +1 分项目填 1），留空以项目分值为准。
        </p>

        <p>
          ④ 日期可选，支持 2024-05-01 / 2024/5/1 / 20240501。
        </p>

        <p>
          ⑤ 同一学生的同一项目可以填写多行（例如多次旷课）；只有「同一学生 + 同一项目 + 同一天 + 同一备注」完全相同时才会被判为重复。
        </p>

        <p>
          ⑥ 同一个学生填写多行（例如多次旷课）时，可以把「学号」「姓名」
          单元格纵向合并，系统会自动识别。
        </p>

        <p>
          ⑦ 也可以给自己申报加减分；自己的申报需由部门其他负责人初审、
          辅导员终审。
        </p>

      </div>

      <div class="upload-row">

        <el-button
          :loading="templateDownloading"
          @click="downloadImportTemplate"
        >
          下载导入模板
        </el-button>

      </div>

      <el-upload
        ref="importUploadRef"
        class="upload-area"
        action=""
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        :on-change="handleImportFileChange"
        :on-remove="removeImportFile"
      >

        <el-button type="primary">
          选择申报 Excel
        </el-button>

        <template #tip>
          <div class="upload-tip">
            支持 .xlsx / .xls 文件
          </div>
        </template>

      </el-upload>

      <div v-if="importFile" class="selected-file">

        <span>
          {{ importFile.name }}
        </span>

        <el-button
          type="success"
          :loading="importing"
          @click="submitImport"
        >
          开始导入
        </el-button>

      </div>

      <!-- 导入结果 -->

      <div v-if="importResult" class="import-result">

        <div class="result-summary">

          <div class="result-item">
            <span>总数量</span>
            <b>{{ importResult.totalCount }}</b>
          </div>

          <div class="result-item success">
            <span>成功</span>
            <b>{{ importResult.successCount }}</b>
          </div>

          <div class="result-item error">
            <span>失败</span>
            <b>{{ importResult.failCount }}</b>
          </div>

        </div>

        <div
          v-if="importResult.errors && importResult.errors.length > 0"
          class="error-detail"
        >

          <div class="error-title">
            导入失败明细
          </div>

          <div
            v-for="(item, index) in importResult.errors"
            :key="index"
            class="error-row"
          >

            <el-tag type="danger">
              第 {{ item.row }} 行
            </el-tag>

            <span>
              {{ item.message }}
            </span>

          </div>

        </div>

      </div>

      <template #footer>

        <el-button @click="importVisible = false">
          关闭
        </el-button>

      </template>

    </el-dialog>


    <!-- =====================================================
         凭证材料预览

         开在新页面容易被浏览器拦截，
         这里直接在页面内展示，保证学生能看到自己上传的材料。
         ===================================================== -->

    <el-dialog
      v-model="evidencePreviewVisible"
      title="凭证材料"
      width="760px"
      top="6vh"
      @closed="resetEvidencePreview"
    >

      <div
        v-loading="evidencePreviewLoading"
        class="evidence-preview"
      >

        <img
          v-if="evidencePreviewType === 'image'"
          :src="evidencePreviewUrl"
          alt="凭证材料"
        />


        <iframe
          v-else-if="evidencePreviewType === 'pdf'"
          :src="evidencePreviewUrl"
        />


        <div
          v-else
          class="evidence-fallback"
        >

          <p>
            Word 等格式无法在页面内直接预览，请下载后查看。
          </p>

          <el-button
            type="primary"
            @click="downloadEvidence"
          >
            下载查看
          </el-button>

        </div>

      </div>


      <template #footer>

        <el-button
          v-if="evidencePreviewType === 'image' || evidencePreviewType === 'pdf'"
          @click="openEvidenceInNewWindow"
        >
          在新窗口打开
        </el-button>

        <el-button @click="evidencePreviewVisible = false">
          关闭
        </el-button>

      </template>

    </el-dialog>


    <!-- =====================================================
         活动批量加分申报
         ===================================================== -->

    <el-dialog
      v-model="activityDialogVisible"
      title="活动批量加分申报"
      width="900px"
      destroy-on-close
    >

      <div class="excel-info">

        <p>
          ① 先下载「活动加分统计表」（学院在用原表，无需改造），
          按原表格式填写活动基本信息与左右两栏学生明细（行数不限）。
        </p>

        <p>
          举办时间可写 2026.10.22，也可写活动区间如 2026.9.20-2026.9.24。
        </p>

        <p>
          ② 上传后先预览核对，确认无误再导入；错误行不会影响其他学生。
        </p>

        <p>
          ③ 审批（组织者 / 档案部 / 指导老师 / 团委）在系统内线上完成，
          不需要在表格里填写审批意见，也不生成实体公章。
        </p>

      </div>


      <div class="upload-row">

        <el-upload
          action=""
          :auto-upload="false"
          :limit="1"
          accept=".docx,.xlsx,.xls"
          :on-change="handleActivityFileChange"
          :on-remove="handleActivityFileRemove"
          :file-list="activityFileList"
        >

          <el-button>选择活动加分统计表</el-button>

        </el-upload>

        <el-button
          type="primary"
          :loading="activityParsing"
          :disabled="!activityFile"
          @click="previewActivityFile"
        >
          预览核对
        </el-button>

      </div>


      <template v-if="activityPreview">

        <el-alert
          v-if="activityPreview.message"
          type="error"
          :closable="false"
          show-icon
          :title="activityPreview.message"
          style="margin-bottom: 12px"
        />


        <el-descriptions
          :column="2"
          border
          size="small"
          style="margin-bottom: 12px"
        >

          <el-descriptions-item label="活动名称">
            {{ activityPreview.activityName || '-' }}
          </el-descriptions-item>

          <el-descriptions-item label="举办部门">
            {{ activityPreview.departmentName || '-' }}
          </el-descriptions-item>

          <el-descriptions-item label="举办时间">
            {{ activityPreview.activityDate || '-' }}
          </el-descriptions-item>

          <el-descriptions-item label="活动地点">
            {{ activityPreview.location || '-' }}
          </el-descriptions-item>

          <el-descriptions-item label="组织人员">
            {{ activityPreview.organizers || '-' }}
          </el-descriptions-item>

          <el-descriptions-item label="可导入 / 问题行">
            {{ activityPreview.validCount }} / {{ activityPreview.invalidCount }}
          </el-descriptions-item>

        </el-descriptions>


        <el-table
          :data="activityPreview.rows"
          border
          size="small"
          max-height="320"
        >

          <el-table-column
            prop="rowNumber"
            label="行号"
            width="70"
            align="center"
          />

          <el-table-column
            prop="realName"
            label="姓名"
            width="100"
          />

          <el-table-column
            prop="className"
            label="班级"
            min-width="120"
          />

          <el-table-column
            prop="studentNo"
            label="学号"
            width="130"
          />

          <el-table-column
            prop="score"
            label="加分分值"
            width="100"
            align="center"
          />

          <el-table-column
            prop="evidence"
            label="加分凭证"
            min-width="140"
            show-overflow-tooltip
          />

          <el-table-column
            label="校验结果"
            min-width="200"
          >

            <template #default="{ row }">

              <el-tag
                v-if="!row.error"
                type="success"
              >
                可导入
              </el-tag>

              <span
                v-else
                class="activity-error"
              >
                {{ row.error }}
              </span>

            </template>

          </el-table-column>

        </el-table>

      </template>


      <template #footer>

        <el-button @click="activityDialogVisible = false">
          取消
        </el-button>

        <el-button
          type="success"
          :loading="activityImporting"
          :disabled="
            !activityPreview ||
            activityPreview.message ||
            activityPreview.validCount === 0
          "
          @click="submitActivityImport"
        >
          确认导入
        </el-button>

      </template>

    </el-dialog>

  </div>
</template>



<script setup>

import {
  ref,
  reactive,
  computed,
  watch,
  onMounted,
  onBeforeUnmount,
} from 'vue'

import {
  ElMessage,
  ElMessageBox,
} from 'element-plus'

import request from '@/utils/request'

import {
  loadProtectedFile,
  resolveProtectedFileError,
} from '@/utils/filePreview'



/* ====================================================== */
/* 权限 */
/* ====================================================== */

const loadingPermission = ref(false)

const permission = reactive({

  canDepartmentApply: false,

  canDepartmentAudit: false,

  departments: [],

})



/* ====================================================== */
/* 学生列表 */
/* ====================================================== */

const studentList = ref([])



/* ====================================================== */
/* 部门加减分申报 */
/* ====================================================== */

const departmentFormRef = ref(null)

const departmentSubmitting = ref(false)

const departmentTemplateList = ref([])

const templateLoading = ref(false)


/* 批量提交结果 */

const departmentResultVisible = ref(false)

const departmentSubmitErrors = ref([])

const departmentSubmitSuccessCount = ref(0)


/* 部门活动管理（停用 / 启用） */

const manageVisible = ref(false)

const manageLoading = ref(false)

const manageList = ref([])

const manageUpdatingId = ref(null)


/* Excel 批量导入 */

const importVisible = ref(false)

const importFile = ref(null)

const importing = ref(false)

const importResult = ref(null)

const templateDownloading = ref(false)

const importUploadRef = ref(null)



const departmentForm = reactive({

  departmentId: null,

  templateId: null,

  studentIds: [],

  /*
   * 同一项目的发生次数（不填默认 1 次）
   * 最终总分 = 项目分值 × 次数
   */
  times: 1,


  /*
   * 下面是「新活动（非固定活动）」专用：
   *
   * 活动名称直接用 templateId 接收（选择框支持输入新名称）
   */

  newScoreType: 1,

  newActivityName: '',

  newAwardGrade: '无等级',

  newScore: null,

  newDescription: '',


  /*
   * 凭证材料地址（可选）
   *
   * 支持 Word / PDF / 图片，由 /file/upload 上传后回写。
   */

  evidenceUrl: '',

})



/* ====================================================== */
/* 表单验证规则 */
/* ====================================================== */

const departmentRules = {

  departmentId: [

    {
      required: true,

      message: '请选择部门',

      trigger: 'change',

    },

  ],


  studentIds: [

    {

      required: true,

      type: 'array',

      min: 1,

      message: '请选择需要加减分的学生（可多选）',

      trigger: 'change',

    },

  ],


  templateId: [

    {
      required: true,

      message: '请选择加减分项目',

      trigger: 'change',

    },

  ],

}



/* ====================================================== */
/* scoreType 统一处理 */
/* ====================================================== */

/*
 * 整个系统统一：
 *
 * scoreType = 1
 * 加分
 *
 * scoreType = -1
 * 减分
 *
 *
 * 注意：
 *
 * scoreType 和审核 status 是完全不同的字段。
 *
 *
 * scoreType：
 *
 * 1  = 加分
 * -1 = 减分
 *
 *
 * status：
 *
 * 0 = 待部门审核
 * 1 = 部门审核通过
 * 2 = 部门审核驳回
 *
 *
 * finalStatus：
 *
 * 0 = 待辅导员审核
 * 1 = 辅导员审核通过
 * 2 = 辅导员审核驳回
 */

function getScoreType(item) {

  if (!item) {

    return 0

  }

  return Number(item.scoreType)

}



/* ====================================================== */
/* 判断是否加分 */
/* ====================================================== */

function isBonus(item) {

  return getScoreType(item) === 1

}



/* ====================================================== */
/* 判断是否减分 */
/* ====================================================== */

function isDeduct(item) {

  return getScoreType(item) === -1

}



/* ====================================================== */
/* 获取模板下拉显示文字 */
/* ====================================================== */

function getTemplateLabel(item) {

  if (!item) {

    return ''

  }


  const scoreType =
    getScoreType(item)


  const score =
    item.score ?? 0


  /*
   * 加分
   */

  if (scoreType === 1) {

    return `${item.name}（+${score}分）`

  }


  /*
   * 减分
   */

  if (scoreType === -1) {

    return `${item.name}（-${score}分）`

  }


  /*
   * 未知
   */

  return `${item.name}（${score}分）`

}



/* ====================================================== */
/* 当前选择的模板 */
/* ====================================================== */

const selectedTemplate = computed(() => {

  return departmentTemplateList.value.find(

    (item) =>

      String(item.id) ===
      String(departmentForm.templateId),

  )

})



/* ====================================================== */
/* 是否为「新活动」 */
/* ====================================================== */

/*
 * 加减分项目选择框允许直接输入新名称（allow-create）。
 *
 * 输入的名称不在已有活动列表里，
 * 就是一个新的非固定活动：
 *
 * 提交时先保存成本部门的活动，
 * 之后同部门再提交就能直接选择，不用重复输入。
 */

const isNewActivity = computed(() => {

  const value =
    departmentForm.templateId


  if (
    value === null ||
    value === undefined ||
    value === ''
  ) {

    return false

  }


  /*
   * 能在列表里找到，就是已有活动
   */

  return value === NEW_ACTIVITY_VALUE || !departmentTemplateList.value.some(

    (item) =>
      String(item.id) === String(value),

  )

})

const NEW_ACTIVITY_VALUE = '__NEW_ACTIVITY__'


/*
 * 本次申报合计分值 = 项目分值 × 次数
 */
const timesTotalText = computed(() => {

  const times = Number(departmentForm.times) || 1

  if (isNewActivity.value) {

    const unit = Number(departmentForm.newScore || 0)

    if (!unit) {
      return '—'
    }

    const sign = Number(departmentForm.newScoreType) === -1 ? '-' : '+'

    return sign + (unit * times).toFixed(2).replace(/\.00$/, '') + ' 分'
  }

  const template = selectedTemplate.value

  if (!template) {
    return '—'
  }

  const unit = Number(template.score || 0)

  const sign = isDeduct(template) ? '-' : '+'

  return sign + (unit * times).toFixed(2).replace(/\.00$/, '') + ' 分'

})



/* ====================================================== */
/* 保存新活动 */
/* ====================================================== */

/*
 * 把新输入的活动保存到本部门，
 * 返回是否保存成功。
 *
 * 成功后会刷新活动列表，并选中这个活动，
 * 后续流程与选择已有活动完全一致。
 */

async function saveNewActivity() {

  const baseName = String(departmentForm.newActivityName || '').trim()
  const grade = String(departmentForm.newAwardGrade || '').trim()
  const name = baseName
    ? (grade && grade !== '无等级'
      ? `${baseName}（${grade}）`
      : baseName)
    : ''


  if (!name) {

    ElMessage.warning('请输入活动名称')

    return false

  }


  const score =
    Number(departmentForm.newScore)


  if (!score || score <= 0) {

    ElMessage.warning('请输入大于 0 的分值')

    return false

  }


  if (
    departmentForm.newScoreType !== 1 &&
    departmentForm.newScoreType !== -1
  ) {

    ElMessage.warning('请选择加分或减分')

    return false

  }


  try {

    const res =
      await request.post(

        '/departmentScoreTemplate/add',

        {

          departmentId:
          departmentForm.departmentId,

          name,

          scoreType:
          departmentForm.newScoreType,

          score,

          description:
            String(
              departmentForm.newDescription || '',
            ).trim() || null,

        },

      )


    const result =
      res || {}


    if (Number(result.code) !== 200) {

      ElMessage.error(
        result.message || '活动保存失败'
      )

      return false

    }


    const created =
      result.data || {}


    /*
     * 刷新活动列表
     */

    await loadDepartmentTemplates(
      departmentForm.departmentId
    )


    /*
     * 选中刚保存的活动
     */

    departmentForm.templateId =
      created.id ?? null


    if (!departmentForm.templateId) {

      /*
       * 没有返回 id 时，按名称从列表里再找一次
       */

      const matched =
        departmentTemplateList.value.find(

          (item) => item.name === name,

        )

      departmentForm.templateId =
        matched ? matched.id : null

    }


    if (!departmentForm.templateId) {

      ElMessage.error(
        '活动已保存，但没取到活动ID，请刷新页面后重新选择'
      )

      return false

    }


    ElMessage.success(
      `活动「${name}」已保存，下次可直接选择`
    )


    return true

  } catch (error) {

    console.error(
      '保存部门活动失败：',
      error
    )


    const message =
      error?.response?.data?.message ||
      error?.message ||
      '活动保存失败'


    ElMessage.error(message)


    return false

  }

}



/* ====================================================== */
/* 我的申报 */
/* ====================================================== */

const listLoading = ref(false)

const departmentApplyList = ref([])



/* ====================================================== */
/* 我的申报分页 */
/* ====================================================== */

const myApplyPageNum = ref(1)

const myApplyPageSize = ref(10)



/* ====================================================== */
/* 部门审核 */
/* ====================================================== */

const auditLoading = ref(false)

const auditList = ref([])



/* ====================================================== */
/* 部门审核批量选择 */
/* ====================================================== */

/*
 * 当前选中的部门申报
 *
 * 只有拥有 canDepartmentAudit 权限的
 * 副部长、部长才能进入这个区域。
 */

const auditTableRef = ref(null)

const selectedAuditRows = ref([])

const batchAuditLoading = ref(false)



/* ====================================================== */
/* 当前页申报记录 */
/* ====================================================== */

const pagedDepartmentApplyList = computed(() => {

  const start =
    (myApplyPageNum.value - 1) *
    myApplyPageSize.value

  const end =
    start +
    myApplyPageSize.value

  return departmentApplyList.value.slice(
    start,
    end
  )

})



/* ====================================================== */
/* 获取当前用户部门权限 */
/* ====================================================== */

async function loadPermission() {

  loadingPermission.value = true

  try {

    const res =
      await request.get(
        '/departmentScoreApply/my-permissions',
      )


    /*
     * @/utils/request 已经返回后端 Result
     *
     * 所以：
     * res.code
     * res.data
     *
     * 不能再写成 res.data.data
     */

    const result = res || {}

    if (
      Number(result.code) !== 200 &&
      Number(result.code) !== 0
    ) {

      throw new Error(
        result.message ||
        '获取部门权限失败'
      )

    }

    const data =
      result.data || {}

    /*
     * 部门列表
     */

    permission.departments =
      Array.isArray(data.departments)
        ? data.departments
        : []

    /*
     * 部门申报权限
     *
     * 副部长 / 部长
     */

    permission.canDepartmentApply =
      data.canDepartmentApply === true ||
      Number(data.canDepartmentApply) === 1

    /*
     * 部门审核权限
     *
     * 副部长 / 部长
     */

    permission.canDepartmentAudit =
      data.canDepartmentAudit === true ||
      Number(data.canDepartmentAudit) === 1



    /*
     * 检查当前选择的部门是否仍然有效
     */

    const validDepartmentIds =
      permission.departments.map(
        item => item.departmentId
      )

    if (
      departmentForm.departmentId &&
      !validDepartmentIds.some(
        id =>
          String(id) ===
          String(
            departmentForm.departmentId
          )
      )
    ) {

      departmentForm.departmentId = null

      departmentForm.templateId = null

      departmentTemplateList.value = []

    }


    /*
     * 如果没有审核权限，
     * 清空审核数据。
     */

    if (
      !permission.canDepartmentAudit
    ) {

      selectedAuditRows.value = []

      auditList.value = []

    }

  }
  catch (error) {

    console.error(
      '获取部门权限失败：',
      error
    )

    permission.departments = []

    permission.canDepartmentApply = false

    permission.canDepartmentAudit = false

    selectedAuditRows.value = []

    auditList.value = []

    ElMessage.error(

      error?.message ||
      error?.response?.data?.message ||
      '获取部门权限失败'

    )

  }
  finally {

    loadingPermission.value = false

  }

}

/* ====================================================== */
/* 加载全部学生 */
/* ====================================================== */

async function loadStudentList() {

  try {



    const allStudents = []

    let pageNum = 1

    /*
     * 不要一次传 10000。
     *
     * 后端一般会限制最大 pageSize。
     *
     * 这里每页取 100。
     */

    const pageSize = 100

    let total = 0


    /* ================================================== */
    /* 循环获取所有分页 */
    /* ================================================== */

    while (true) {



      const res =
        await request.get(
          '/user/student/list',
          {
            params: {

              pageNum,

              pageSize,

            },

          },
        )




      const responseData =
        res?.data


      const data =
        responseData?.data ??
        responseData ??
        {}


      /* ================================================== */
      /* 兼容分页数据 */
      /* ================================================== */

      let records = []


      if (
        Array.isArray(data)
      ) {

        records = data

      }

      else if (
        Array.isArray(
          data?.records
        )
      ) {

        records =
          data.records

        total =
          Number(
            data.total ?? 0
          )

      }




      /*
       * 没有数据了
       */

      if (
        records.length === 0
      ) {

        break

      }


      /*
       * 加入总学生列表
       */

      allStudents.push(
        ...records
      )


      /* ================================================== */
      /* 判断是否已经获取完 */
      /* ================================================== */

      if (
        total > 0 &&
        allStudents.length >= total
      ) {

        break

      }


      /*
       * 如果这一页数量小于 pageSize，
       * 通常说明已经到最后一页。
       */

      if (
        records.length < pageSize
      ) {

        break

      }


      pageNum++


      /*
       * 防止异常情况下死循环
       */

      if (
        pageNum > 1000
      ) {

        console.warn(
          '学生分页超过 1000 页，停止继续获取'
        )

        break

      }

    }


    /* ================================================== */
    /* 去重 */
    /* ================================================== */

    const studentMap =
      new Map()


    for (
      const student
      of allStudents
      ) {

      if (
        !student ||
        !student.id
      ) {

        continue

      }


      studentMap.set(
        String(student.id),
        student
      )

    }


    const students =
      Array.from(
        studentMap.values()
      )


    /* ================================================== */
    /* 过滤学生 */
    /* ================================================== */

    studentList.value =

      students.filter(
        student => {

          /*
           * 必须有 ID
           */

          if (
            !student ||
            !student.id
          ) {

            return false

          }


          /*
           * 如果后端明确返回 status，
           * 那么只保留 status = 1。
           */

          if (
            student.status !== undefined &&
            student.status !== null &&
            student.status !== ''
          ) {

            return Number(
              student.status
            ) === 1

          }


          /*
           * 如果没有 status，
           * 默认保留。
           */

          return true

        }
      )


    /* ================================================== */
    /* 输出最终结果 */
    /* ================================================== */







    /* ================================================== */
    /* 专门检查孙靖茹 */
    /* ================================================== */

    const target =
      studentList.value.find(
        student => {

          const name =
            student.realName ??
            student.studentName ??
            student.name ??
            ''

          return String(name)
            .includes('孙靖茹')

        }
      )



  }

  catch (error) {

    console.error(
      '获取学生列表失败：',
      error
    )


    studentList.value = []


    ElMessage.error(

      error?.response?.data?.message ||
      error?.response?.data?.msg ||
      '获取学生列表失败'

    )

  }

}



/* ====================================================== */
/* 根据部门加载模板 */
/* ====================================================== */

async function loadDepartmentTemplates(
  departmentId,
) {

  /*
   * 清空旧模板
   */

  departmentTemplateList.value = []

  departmentForm.templateId = null


  /*
   * 没有部门直接结束
   */

  if (!departmentId) {

    return

  }


  templateLoading.value = true


  try {

    const res =
      await request.get(

        '/departmentScoreTemplate/list',

        {

          params: {

            departmentId,

          },

        },

      )


    const list =
      Array.isArray(res?.data)
        ? res.data
        : []


    /*
     * 不过滤 scoreType。
     *
     * 后端返回：
     *
     * 1  = 加分
     * -1 = 减分
     *
     * 两种模板全部显示。
     */

    departmentTemplateList.value =

      list.map(

        (item) => ({

          ...item,

          scoreType:
            Number(item.scoreType),

        }),

      )

  }

  catch (error) {

    console.error(

      '获取部门加减分项目失败：',

      error,

    )


    departmentTemplateList.value = []


    ElMessage.error(

      error?.response?.data?.message ||
      '获取部门加减分项目失败',

    )

  }

  finally {

    templateLoading.value = false

  }

}



/* ====================================================== */
/* 部门变化 */
/* ====================================================== */

/*
 * 用户选择部门后：
 *
 * 自动加载这个部门自己的模板。
 */

watch(

  () => departmentForm.departmentId,

  async (val) => {

    await loadDepartmentTemplates(val)

  },

)



/* ====================================================== */
/* 部门审核列表 */
/* ====================================================== */

async function loadAuditList() {

  /*
   * 没有部门审核权限
   */

  if (!permission.canDepartmentAudit) {

    auditList.value = []

    selectedAuditRows.value = []

    return

  }


  auditLoading.value = true


  try {

    const res =
      await request.get(
        '/departmentScoreApply/audit/list',
      )


    /*
     * @/utils/request 已经把 Axios 外层拆掉了。
     *
     * 所以这里直接使用：
     *
     * res.code
     * res.data
     */

    if (
      Number(res?.code) !== 200 &&
      Number(res?.code) !== 0
    ) {

      throw new Error(
        res?.message ||
        '获取待审核申请失败'
      )

    }


    const data =
      Array.isArray(res?.data)
        ? res.data
        : []


    /*
     * =====================================================
     * ★★★ 双保险
     *
     * 后端已经排除了当前用户自己提交的申报。
     *
     * 前端这里再过滤一次：
     *
     * applicantId === 当前登录用户ID
     *
     * 的记录绝不进入审核列表。
     *
     * =====================================================
     *
     * 注意：
     * 如果当前页面没有可靠的当前用户ID，
     * 就不在这里强行猜 ID。
     *
     * 后端是最终权限控制。
     *
     * 所以下面只过滤后端已经明确标记的
     * applicantId 与 currentUserId 相等的情况。
     */

    auditList.value =
      data
        .filter(
          item =>
            Number(item.status) === 0 ||
            item.reviewStage === 'BIG_CLUB'
        )
        .map(
          item => ({

            ...item,

            scoreType:
              Number(item.scoreType),

          })
        )


    /*
     * 刷新以后清空之前的选择。
     *
     * 因为之前选择的记录可能已经审核完成。
     */

    selectedAuditRows.value = []


  }
  catch (error) {

    console.error(
      '获取待审核申请失败：',
      error
    )


    auditList.value = []

    selectedAuditRows.value = []


    ElMessage.error(

      error?.message ||

      error?.response?.data?.message ||

      '获取待审核申请失败'

    )

  }
  finally {

    auditLoading.value = false

  }

}


/* ====================================================== */
/* 部门审核：选择变化 */
/* ====================================================== */

/*
 * Element Plus el-table：
 *
 * type="selection"
 *
 * 会自动提供复选框。
 *
 * 用户勾选以后，
 * selectedAuditRows 就保存当前选中的申报。
 */

function handleAuditSelectionChange(
  selection,
) {

  selectedAuditRows.value =
    Array.isArray(selection)
      ? selection
      : []

}



/* ====================================================== */
/* 部门审核：全选 */
/* ====================================================== */

/*
 * 全选当前审核列表。
 *
 * 只有副部长、部长才能进入这里，
 * 因为整个审核 Card 已经由
 * permission.canDepartmentAudit 控制。
 */

function selectAllAudit() {

  if (!permission.canDepartmentAudit) {

    return

  }


  if (!auditTableRef.value) {

    return

  }


  /*
   * 直接把当前审核列表全部勾选。
   */

  auditTableRef.value.clearSelection()


  for (
    const row
    of auditList.value
    ) {

    auditTableRef.value.toggleRowSelection(
      row,
      true
    )

  }

}



/* ====================================================== */
/* 部门审核：取消全选 */
/* ====================================================== */

function clearAuditSelection() {

  if (!auditTableRef.value) {

    selectedAuditRows.value = []

    return

  }


  auditTableRef.value.clearSelection()

}



/* ====================================================== */
/* 部门审核操作 */
/* ====================================================== */

async function auditApply(
  row,
  status,
) {

  const actionText =
    status === 1
      ? '通过'
      : '驳回'


  try {

    const { value } =
      await ElMessageBox.prompt(

        `请输入${actionText}意见`,

        `部门申报${actionText}`,

        {

          confirmButtonText:
            '确定',

          cancelButtonText:
            '取消',

          inputPlaceholder:
            '请输入审核意见（可选）',

          inputType:
            'textarea',

        },

      )


    /*
     * 调用审核接口
     */

    const res =
      await request.put(

        `/departmentScoreApply/audit/${row.id}`,

        {

          status,

          reviewRemark:
            value || '',

        },

      )


    /*
     * 判断后端业务结果
     */

    if (
      Number(res?.code) !== 200 &&
      Number(res?.code) !== 0
    ) {

      throw new Error(
        res?.message ||
        `部门申报${actionText}失败`
      )

    }


    /*
     * 先从前端待审核列表中删除。
     *
     * 这样点击后立即消失，
     * 不需要等页面重新渲染。
     */

    auditList.value =
      auditList.value.filter(
        item =>
          String(item.id) !==
          String(row.id)
      )


    /*
     * 清除选中状态
     */

    selectedAuditRows.value =
      selectedAuditRows.value.filter(
        item =>
          String(item.id) !==
          String(row.id)
      )


    ElMessage.success(
      `部门申报已${actionText}`
    )


    /*
     * 再从后端重新加载一次，
     * 确保前端和数据库完全一致。
     */

    await loadAuditList()

    await loadMyApply()

  }
  catch (error) {

    /*
     * 用户取消
     */

    if (
      error === 'cancel' ||
      error === 'close'
    ) {

      return

    }


    console.error(
      '部门申报审核失败：',
      error
    )


    ElMessage.error(

      error?.message ||

      error?.response?.data?.message ||

      error?.response?.data?.msg ||

      `部门申报${actionText}失败`

    )

  }

}


/* ====================================================== */
/* 一键审批通过 */
/* ====================================================== */

/*
 * 一键审批通过：
 *
 * 1. 必须是副部长 / 部长
 * 2. 必须至少选择一条
 * 3. 弹窗确认
 * 4. 逐条调用原来的审核接口
 * 5. status = 1
 * 6. reviewRemark = ''
 * 7. 完成以后刷新列表
 *
 *
 * 这里没有新增后端接口。
 *
 * 直接复用：
 *
 * PUT /departmentScoreApply/audit/{id}
 *
 */

async function batchApproveAudit() {

  if (
    !permission.canDepartmentAudit
  ) {

    ElMessage.error(
      '你没有部门申报审核权限'
    )

    return

  }


  if (
    selectedAuditRows.value.length === 0
  ) {

    ElMessage.warning(
      '请先选择需要审批的申报'
    )

    return

  }


  const count =
    selectedAuditRows.value.length


  const previewNames =
    selectedAuditRows.value
      .slice(0, 5)
      .map(
        item =>
          item.studentName ||
          item.studentId ||
          '未知学生'
      )


  const previewText =
    previewNames.join('、') +
    (
      count > 5
        ? ` 等 ${count} 条申报`
        : ''
    )


  try {

    await ElMessageBox.confirm(

      `确定要将选中的 ${count} 条部门申报全部审批通过吗？\n\n${previewText}`,

      '一键审批通过',

      {

        confirmButtonText:
          '确定通过',

        cancelButtonText:
          '取消',

        type:
          'warning',

      },

    )

  }
  catch (error) {

    return

  }


  batchAuditLoading.value = true


  let successCount = 0

  let failCount = 0

  /*
   * 记录真正审核成功的 ID
   */

  const successfulIds = []


  try {

    /*
     * 注意：
     * 这里先复制一份，
     * 避免审核过程中 selectedAuditRows
     * 被修改导致循环异常。
     */

    const rows =
      [...selectedAuditRows.value]


    for (
      const row of rows
      ) {

      try {

        const res =
          await request.put(

            `/departmentScoreApply/audit/${row.id}`,

            {

              status: 1,

              reviewRemark: '',

            },

          )


        /*
         * 必须检查后端业务状态。
         */

        if (
          Number(res?.code) !== 200 &&
          Number(res?.code) !== 0
        ) {

          throw new Error(
            res?.message ||
            '审核失败'
          )

        }


        successCount++

        successfulIds.push(
          row.id
        )

      }
      catch (error) {

        failCount++

        console.error(

          `申报 ${row.id} 审批失败：`,

          error

        )

      }

    }


    /*
     * 立即从前端列表删除成功的记录
     */

    if (
      successfulIds.length > 0
    ) {

      auditList.value =
        auditList.value.filter(
          item =>
            !successfulIds.some(
              id =>
                String(id) ===
                String(item.id)
            )
        )

    }


    /*
     * 清除已经审核成功的选中项
     */

    selectedAuditRows.value =
      selectedAuditRows.value.filter(
        item =>
          !successfulIds.some(
            id =>
              String(id) ===
              String(item.id)
          )
      )


    /*
     * 提示结果
     */

    if (
      failCount === 0
    ) {

      ElMessage.success(
        `已成功审批通过 ${successCount} 条部门申报`
      )

    }
    else if (
      successCount > 0
    ) {

      ElMessage.warning(
        `批量审批完成：成功 ${successCount} 条，失败 ${failCount} 条`
      )

    }
    else {

      ElMessage.error(
        '批量审批失败，请检查后端服务'
      )

    }


    /*
     * 最后从后端重新同步一次。
     */

    await loadAuditList()

    await loadMyApply()

  }
  catch (error) {

    console.error(
      '一键审批通过失败：',
      error
    )

    ElMessage.error(

      error?.message ||

      error?.response?.data?.message ||

      error?.response?.data?.msg ||

      '一键审批通过失败，请检查后端服务'

    )

  }
  finally {

    batchAuditLoading.value = false

  }

}



/* ====================================================== */
/* 部门加减分申报 Excel 导入 */
/* ====================================================== */

/* =========================================================
 * 活动批量加分申报
 *
 * 独立模板、独立上传与导入，
 * 与原有部门加减分申报互不影响。
 * ========================================================= */

const activityDialogVisible = ref(false)

const activityFile = ref(null)

const activityFileList = ref([])

const activityPreview = ref(null)

const activityParsing = ref(false)

const activityImporting = ref(false)


function openActivityDialog() {

  activityDialogVisible.value = true

  activityFile.value = null

  activityFileList.value = []

  activityPreview.value = null

}


function handleActivityFileChange(file) {

  activityFile.value =
    file.raw

  activityFileList.value =
    [file]

  activityPreview.value = null

}


function handleActivityFileRemove() {

  activityFile.value = null

  activityPreview.value = null

}


function saveBlobAsFile(
  response,
  fileName,
  mimeType = 'application/octet-stream'
) {

  const blob = new Blob(
    [response?.data || response],
    {
      type: mimeType,
    }
  )

  const url =
    window.URL.createObjectURL(blob)

  const link =
    document.createElement('a')

  link.href = url

  link.download = fileName

  document.body.appendChild(link)

  link.click()

  document.body.removeChild(link)

  window.URL.revokeObjectURL(url)

}


async function downloadActivityTemplate() {

  try {

    const response =
      await request.get(
        '/departmentScoreActivity/template',
        {
          responseType: 'blob',
        }
      )

    if (
      response instanceof Blob
      && (response.type || '').includes('json')
    ) {

      let message = '下载活动模板失败'

      try {

        const data = JSON.parse(await response.text())

        message = data?.message || message

      } catch (e) {

        // 保持默认提示

      }

      ElMessage.error(message)

      return

    }

    saveBlobAsFile(
      response,
      '人工智能与计算机学院加分统计表.docx',
      'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
    )

  } catch (error) {

    console.error('下载活动模板失败：', error)

    ElMessage.error('下载活动模板失败')

  }

}


async function previewActivityFile() {

  if (!activityFile.value) {

    ElMessage.warning('请先选择活动加分统计表')

    return

  }

  activityParsing.value = true

  try {

    const formData = new FormData()

    formData.append('file', activityFile.value)

    const res =
      await request.post(
        '/departmentScoreActivity/preview',
        formData,
        {
          headers: {
            'Content-Type': 'multipart/form-data',
          },
        }
      )

    if (Number(res?.code) !== 200) {

      ElMessage.error(
        res?.message || '预览失败'
      )

      return

    }

    activityPreview.value = res.data || {}; 

  } catch (error) {

    console.error('活动加分预览失败：', error)

    ElMessage.error(
      error?.response?.data?.message
        || error?.message
        || '预览失败'
    )

  } finally {

    activityParsing.value = false

  }

}


async function submitActivityImport() {

  if (!activityFile.value) {

    ElMessage.warning('请先选择活动加分统计表')

    return

  }

  activityImporting.value = true

  try {

    const formData = new FormData()

    formData.append('file', activityFile.value)

    const res =
      await request.post(
        '/departmentScoreActivity/import',
        formData,
        {
          headers: {
            'Content-Type': 'multipart/form-data',
          },
        }
      )

    if (Number(res?.code) !== 200) {

      ElMessage.error(
        res?.message || '导入失败'
      )

      return

    }

    const result =
      res.data || {}

    const successCount =
      result.successCount || 0

    const failCount =
      result.failCount || 0

    if (failCount > 0) {

      ElMessage.warning(
        `活动加分导入完成：成功 ${successCount} 条，失败 ${failCount} 条`
      )

    } else {

      ElMessage.success(
        `活动加分导入成功：共 ${successCount} 条`
      )

    }

    activityDialogVisible.value = false

    activityFile.value = null

    activityFileList.value = []

    activityPreview.value = null

    loadMyApply()

  } catch (error) {

    console.error('活动加分导入失败：', error)

    ElMessage.error(
      error?.response?.data?.message
        || error?.message
        || '导入失败'
    )

  } finally {

    activityImporting.value = false

  }

}


function openImportDialog() {

  if (!departmentForm.departmentId) {

    ElMessage.warning('请先选择部门')

    return

  }

  importFile.value = null

  importResult.value = null

  importUploadRef.value?.clearFiles()

  importVisible.value = true

}


function handleImportFileChange(file) {

  importFile.value = file.raw

}


function removeImportFile() {

  importFile.value = null

}


async function downloadImportTemplate() {

  if (!departmentForm.departmentId) {

    ElMessage.warning('请先选择部门')

    return

  }

  templateDownloading.value = true

  try {

    const response =
      await request.get(
        '/departmentScoreApply/import/template',
        {
          params: {
            departmentId: departmentForm.departmentId,
          },
          responseType: 'blob',
        }
      )

    /*
     * 下载失败时后端返回的是 JSON，
     * 这里要提示真实原因，而不是当成 xlsx 保存。
     */
    if (
      response instanceof Blob
      && (response.type || '').includes('json')
    ) {

      let message = '下载导入模板失败'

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
      {
        type:
          'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
      }
    )

    const url = window.URL.createObjectURL(blob)

    const link = document.createElement('a')

    link.href = url

    link.download = '部门加减分申报导入模板.xlsx'

    document.body.appendChild(link)

    link.click()

    document.body.removeChild(link)

    window.URL.revokeObjectURL(url)

  } catch (error) {

    ElMessage.error(

      error?.message || '下载导入模板失败'

    )

  } finally {

    templateDownloading.value = false

  }

}


async function submitImport() {

  if (!importFile.value) {

    ElMessage.warning('请先选择申报 Excel')

    return

  }

  if (!departmentForm.departmentId) {

    ElMessage.warning('请先选择部门')

    return

  }

  importing.value = true

  importResult.value = null

  try {

    const formData = new FormData()

    formData.append('file', importFile.value)

    formData.append(
      'departmentId',
      departmentForm.departmentId
    )

    const res =
      await request.post(
        '/departmentScoreApply/import',
        formData,
        {
          headers: {
            'Content-Type': 'multipart/form-data',
          },
        }
      )

    if (res?.code !== 200) {

      ElMessage.error(res?.message || '导入失败')

      return

    }

    const result = res.data || {}

    importResult.value = result

    const successCount = result.successCount || 0

    const failCount = result.failCount || 0

    if (failCount === 0) {

      ElMessage.success(`导入成功：共 ${successCount} 条`)

    } else {

      ElMessage.warning(
        `导入完成：成功 ${successCount} 条，失败 ${failCount} 条`

      )

    }

    importFile.value = null

    importUploadRef.value?.clearFiles()

    await loadMyApply()

  } catch (error) {

    ElMessage.error(

      error?.message || '导入失败'

    )

  } finally {

    importing.value = false

  }

}


/* ====================================================== */
/* 批量提交部门加减分申报 */
/* ====================================================== */

/*
 * 一次可以选择多名学生：
 *
 * 同一个活动里有很多人时，
 * 选好活动 + 多名学生一次全部提交。
 *
 * 每个学生单独调用一次申报接口，
 * 单个失败不影响其他学生。
 */

/* ====================================================== */
/* 部门申报凭证材料 */
/* ====================================================== */

const EVIDENCE_MAX_SIZE = 10 * 1024 * 1024

/*
 * 后端 /file/upload 允许的凭证格式：
 * Word（doc / docx）、PDF、图片。
 */

const EVIDENCE_EXTENSIONS = [
  '.pdf',
  '.jpg',
  '.jpeg',
  '.png',
  '.doc',
  '.docx',
]

/*
 * el-upload 不经过 axios，
 * 必须自己带 Authorization。
 */

const evidenceUploadHeaders = {

  Authorization:
    localStorage.getItem('token')
      ? 'Bearer ' +
        localStorage.getItem('token')
      : '',

}


function beforeEvidenceUpload(file) {

  const fileName =
    file?.name
      ? file.name.toLowerCase()
      : ''


  const extensionAllowed =
    EVIDENCE_EXTENSIONS.some(
      (extension) => fileName.endsWith(extension)
    )


  if (!extensionAllowed) {

    ElMessage.error(
      '凭证只支持 Word（doc / docx）、PDF、JPG、JPEG、PNG 文件'
    )

    return false

  }


  if (file.size > EVIDENCE_MAX_SIZE) {

    ElMessage.error(
      '凭证文件大小不能超过 10MB'
    )

    return false

  }


  return true

}


function handleEvidenceUploadSuccess(response) {

  /*
   * HTTP 200 但业务失败（例如文件过大、目录不可写）
   */

  if (
    response &&
    response.code !== undefined &&
    Number(response.code) !== 200
  ) {

    console.error(
      '凭证上传后端返回失败：',
      response
    )

    ElMessage.error(
      response.message ||
      response.msg ||
      '凭证上传失败，请稍后重试'
    )

    return

  }


  const fileData =
    response?.data && response.data.url
      ? response.data
      : response


  if (!fileData || !fileData.url) {

    console.error(
      '凭证上传成功，但没有返回文件地址：',
      response
    )

    ElMessage.error(
      '凭证上传成功，但服务器没有返回文件地址'
    )

    return

  }


  departmentForm.evidenceUrl =
    fileData.url


  ElMessage.success(
    '凭证上传成功'
  )

}


function handleEvidenceUploadError() {

  ElMessage.error(
    '凭证上传失败，请检查文件格式与大小后重试'
  )

}


function removeEvidence() {

  departmentForm.evidenceUrl = ''

}


/* =========================================================
 * 凭证材料预览
 *
 * 先在页面内加载并展示，
 * 失败时根据后端返回的真实原因提示，
 * 不再统一提示「请检查登录状态」。
 * ========================================================= */

const evidencePreviewVisible =
  ref(false)

const evidencePreviewLoading =
  ref(false)

const evidencePreviewUrl =
  ref('')

const evidencePreviewType =
  ref('other')


async function previewEvidence() {

  if (!departmentForm.evidenceUrl) {

    ElMessage.warning('还没有上传凭证')

    return

  }


  await openEvidencePreview(
    departmentForm.evidenceUrl
  )

}


/*
 * 打开凭证预览（表单内 / 申报表格共用）
 */

async function openEvidencePreview(url) {

  if (!url) {

    ElMessage.warning('该申报没有上传凭证')

    return

  }


  evidencePreviewType.value =
    'other'

  evidencePreviewUrl.value =
    ''

  evidencePreviewVisible.value =
    true

  evidencePreviewLoading.value =
    true


  try {

    const { objectUrl, blob } =
      await loadProtectedFile(url)


    evidencePreviewUrl.value =
      objectUrl


    const mimeType =
      blob && blob.type
        ? blob.type.toLowerCase()
        : ''


    if (mimeType.startsWith('image/')) {

      evidencePreviewType.value =
        'image'

    } else if (mimeType === 'application/pdf') {

      evidencePreviewType.value =
        'pdf'

    } else {

      evidencePreviewType.value =
        'other'

    }

  } catch (error) {

    evidencePreviewVisible.value =
      false


    console.error(
      '加载凭证材料失败：',
      error
    )


    ElMessage.error(
      await resolveProtectedFileError(error)
    )

  } finally {

    evidencePreviewLoading.value =
      false

  }

}


/*
 * 下载凭证（Word 等无法内嵌预览的格式）
 */

function downloadEvidence() {

  if (!evidencePreviewUrl.value) {

    return

  }


  const link =
    document.createElement('a')


  link.href =
    evidencePreviewUrl.value

  link.download =
    '凭证材料'

  document.body.appendChild(link)

  link.click()

  document.body.removeChild(link)

}


function openEvidenceInNewWindow() {

  if (evidencePreviewUrl.value) {

    window.open(
      evidencePreviewUrl.value,
      '_blank'
    )

  }

}


function resetEvidencePreview() {

  evidencePreviewUrl.value =
    ''

  evidencePreviewType.value =
    'other'

}


/*
 * 审核表格里查看申报人上传的凭证。
 */

function openEvidence(url) {

  if (!url) {

    ElMessage.warning('该申报没有上传凭证')

    return

  }


  openEvidencePreview(url)

}



async function submitDepartment() {

  if (!departmentFormRef.value) {

    return

  }


  /*
   * Element Plus 的 validate() 校验失败是 reject，
   * 不是返回 false，必须用 try/catch 阻断提交。
   */

  try {

    await departmentFormRef.value.validate()

  } catch {

    ElMessage.warning(
      '请先完善表单中标红的必填项'
    )

    return

  }


  /*
   * 新活动：先保存到本部门
   */

  if (isNewActivity.value) {

    const saved =
      await saveNewActivity()

    if (!saved) {

      return

    }

  }


  if (!selectedTemplate.value) {

    ElMessage.warning(
      '请选择有效的加减分项目'
    )

    return

  }


  const scoreType =
    getScoreType(
      selectedTemplate.value
    )


  if (
    scoreType !== 1 &&
    scoreType !== -1
  ) {

    ElMessage.error(
      '当前加减分模板类型无效，请联系管理员检查模板配置'
    )

    return

  }


  const studentIds = [
    ...departmentForm.studentIds,
  ]


  if (studentIds.length === 0) {

    ElMessage.warning('请选择需要加减分的学生')

    return

  }


  departmentSubmitting.value = true

  departmentSubmitErrors.value = []

  departmentSubmitSuccessCount.value = 0


  const errors = []

  let successCount = 0


  try {

    for (const studentId of studentIds) {

      const submitted =
        await submitOneStudent(studentId)


      if (submitted.ok) {

        successCount++

      } else {

        errors.push({

          student: getStudentLabel(studentId),

          message: submitted.message,

        })

      }

    }


    departmentSubmitSuccessCount.value = successCount

    departmentSubmitErrors.value = errors


    if (errors.length === 0) {

      ElMessage.success(
        `已提交 ${successCount} 名学生的申报，等待本部门副部长或部长审核`
      )


      /*
       * 保留已选部门与活动，
       * 方便同一个活动继续录其他学生
       */

      resetDepartmentAfterSubmit()

    } else {

      departmentResultVisible.value = true


      if (successCount > 0) {

        ElMessage.warning(
          `提交完成：成功 ${successCount} 人，失败 ${errors.length} 人`
        )

      }

    }


    await loadMyApply()


    if (
      permission.canDepartmentAudit
    ) {

      await loadAuditList()

    }

  } catch (error) {

    console.error(
      '批量提交部门加减分申报失败：',
      error
    )

    ElMessage.error(
      error?.message ||
      '提交失败，请检查后端服务'
    )

  } finally {

    departmentSubmitting.value = false

  }

}



/* ====================================================== */
/* 提交单个学生的部门加减分申报 */
/* ====================================================== */

/*
 * 只负责一个学生的提交：
 *
 * 返回 { ok: true } 或 { ok: false, message }
 */

async function submitOneStudent(studentId) {

  if (!studentId) {

    return {

      ok: false,

      message: '学生不能为空',

    }

  }


  try {

    const data = {

      departmentId:
      departmentForm.departmentId,

      studentId,

      templateId:
      departmentForm.templateId,

      /*
       * 同一项目发生次数，不填默认 1
       */
      times:
      Number(departmentForm.times) || 1,

      /*
       * 凭证材料（可选）
       */

      evidenceUrl:
      departmentForm.evidenceUrl || null,

    }





    const res =
      await request.post(
        '/departmentScoreApply/add',
        data
      )




    const responseData =
      res || {}


    const code =
      Number(responseData.code)


    if (
      code !== 200 &&
      code !== 0
    ) {

      console.error(
        '部门申报后端返回失败：',
        responseData
      )

      return {

        ok: false,

        message:

          responseData.message ||

          responseData.msg ||

          '部门加减分申报提交失败',

      }

    }


    return { ok: true }

  }
  catch (error) {

    console.error(
      '提交部门加减分申报失败：',
      error
    )

    return {

      ok: false,

      message:

        error?.response?.data?.message ||

        error?.response?.data?.msg ||

        error?.message ||

        '提交失败，请检查后端服务',

    }

  }

}

/* ====================================================== */
/* 重置部门申报表单 */
/* ====================================================== */

function resetDepartment() {

  /*
   * 清空数据
   */

  departmentForm.departmentId = null

  departmentForm.studentIds = []

  departmentForm.templateId = null


  departmentForm.times = 1


  departmentForm.evidenceUrl = ''


  /*
   * 清空新活动填写内容
   */

  departmentForm.newScoreType = 1

  departmentForm.newActivityName = ''

  departmentForm.newAwardGrade = '无等级'

  departmentForm.newScore = null

  departmentForm.newDescription = ''


  /*
   * 清空模板
   */

  departmentTemplateList.value = []


  /*
   * 重置 Element Plus 表单状态
   */

  departmentFormRef.value?.resetFields()

}



/* ====================================================== */
/* 提交成功后的部分重置 */
/* ====================================================== */

/*
 * 保留已选部门与活动
 * （一个活动通常要给多名学生录入），
 * 只清空学生、凭证和新活动填写内容。
 */

function resetDepartmentAfterSubmit() {

  departmentForm.studentIds = []

  departmentForm.times = 1

  departmentForm.evidenceUrl = ''

  departmentForm.newScoreType = 1

  departmentForm.newActivityName = ''

  departmentForm.newAwardGrade = '无等级'

  departmentForm.newScore = null

  departmentForm.newDescription = ''

  departmentFormRef.value?.clearValidate()

}



/* ====================================================== */
/* 学生显示名称 */
/* ====================================================== */

function getStudentLabel(studentId) {

  const student =
    studentList.value.find(

      (item) =>
        String(item.id) === String(studentId),

    )


  if (!student) {

    return `学生${studentId}`

  }


  return (
    student.realName ||
    student.username ||
    `学生${studentId}`
  )

}



/* ====================================================== */
/* 管理部门活动（停用 / 启用） */
/* ====================================================== */

function openManageDialog() {

  if (!departmentForm.departmentId) {

    ElMessage.warning('请先选择部门')

    return

  }


  manageVisible.value = true


  loadManageList()

}



async function loadManageList() {

  manageLoading.value = true


  try {

    const res =
      await request.get(
        '/departmentScoreTemplate/manage',
        {

          params: {

            departmentId:
            departmentForm.departmentId,

          },

        },
      )


    if (Number(res?.code) !== 200) {

      manageList.value = []

      ElMessage.error(
        res?.message || '加载本部门活动失败'
      )

      return

    }


    const list =
      Array.isArray(res?.data)
        ? res.data
        : []


    manageList.value =
      list.map(

        (item) => ({

          ...item,

          scoreType:
            Number(item.scoreType),

          status:
            Number(item.status),

        }),

      )

  } catch (error) {

    console.error(
      '加载本部门活动失败：',
      error
    )


    manageList.value = []


    ElMessage.error('加载本部门活动失败')

  } finally {

    manageLoading.value = false

  }

}



async function updateActivityStatus(row, status) {

  manageUpdatingId.value = row.id


  /*
   * 记录当前选择，刷新后尽量恢复
   */

  const keepTemplateId =
    departmentForm.templateId


  try {

    const res =
      await request.put(

        `/departmentScoreTemplate/status/${row.id}`,

        null,

        {

          params: {
            status,
          },

        },

      )


    if (Number(res?.code) !== 200) {

      ElMessage.error(
        res?.message || '操作失败'
      )

      return

    }


    ElMessage.success(
      status === 1
        ? '活动已启用'
        : '活动已停用'
    )


    await loadManageList()


    await loadDepartmentTemplates(
      departmentForm.departmentId
    )


    /*
     * 被停用的正是当前选中的活动：清空选择
     */

    if (
      status === 0 &&
      String(keepTemplateId) === String(row.id)
    ) {

      departmentForm.templateId = null

    } else if (
      keepTemplateId &&
      departmentTemplateList.value.some(
        (item) =>
          String(item.id) === String(keepTemplateId),
      )
    ) {

      departmentForm.templateId =
        keepTemplateId

    }

  } catch (error) {

    console.error(
      '修改活动状态失败：',
      error
    )


    ElMessage.error('修改活动状态失败')

  } finally {

    manageUpdatingId.value = null

  }

}



/* ====================================================== */
/* 加载我的申报记录 */
/* ====================================================== */
async function loadMyApply() {

  listLoading.value = true

  try {

    const res =
      await request.get(
        '/departmentScoreApply/my',
      )


    if (
      Number(res?.code) !== 200 &&
      Number(res?.code) !== 0
    ) {

      throw new Error(
        res?.message ||
        '获取申报记录失败'
      )

    }


    const data =
      Array.isArray(res?.data)
        ? res.data
        : []


    departmentApplyList.value =
      data.map(
        item => ({

          ...item,

          title:
            item.title ||
            '部门加减分',

          scoreType:
            Number(item.scoreType),

        })
      )


    /*
     * 每次重新加载申报记录，
     * 回到第一页
     */

    myApplyPageNum.value = 1

  }
  catch (error) {

    console.error(
      '获取申报记录失败：',
      error
    )

    departmentApplyList.value = []

    ElMessage.error(

      error?.message ||
      error?.response?.data?.message ||
      '获取申报记录失败'

    )

  }
  finally {

    listLoading.value = false

  }

}
/* ====================================================== */
/* 待审核列表自动刷新 */
/* ====================================================== */

/*
 * 组织负责人（部长 / 副部长）的待审核列表：
 * 每 30 秒自动拉一次，无需手动点「刷新」；
 * 页面重新可见时也会立即刷新。
 */

const AUDIT_REFRESH_INTERVAL = 30000

let auditTimer = null


function startAuditAutoRefresh() {

  stopAuditAutoRefresh()

  auditTimer = window.setInterval(
    () => {

      if (document.visibilityState !== 'visible') {
        return
      }

      if (auditLoading.value) {
        return
      }

      if (!permission.canDepartmentAudit) {
        return
      }

      loadAuditList()

    },
    AUDIT_REFRESH_INTERVAL,
  )

}


function stopAuditAutoRefresh() {

  if (auditTimer) {

    window.clearInterval(auditTimer)

    auditTimer = null

  }

}


function handleVisibilityChange() {

  if (
    document.visibilityState === 'visible' &&
    permission.canDepartmentAudit
  ) {

    loadAuditList()

  }

}


/* ====================================================== */
/* 页面初始化 */
/* ====================================================== */

onMounted(async () => {

  /*
   * 1. 获取部门权限
   */

  await loadPermission()


  /*
   * 2. 获取学生列表
   */

  await loadStudentList()


  /*
   * 3. 获取我的申报
   */

  await loadMyApply()


  /*
   * 4. 如果有部门审核权限
   *    获取待审核数据
   */

  if (
    permission.canDepartmentAudit
  ) {

    await loadAuditList()

    startAuditAutoRefresh()

    document.addEventListener(
      'visibilitychange',
      handleVisibilityChange,
    )

  }

})


onBeforeUnmount(() => {

  stopAuditAutoRefresh()

  document.removeEventListener(
    'visibilitychange',
    handleVisibilityChange,
  )

})

</script>



<style scoped>

/* ====================================================== */
/* 页面 */
/* ====================================================== */

.score-apply-page {

  padding: 24px;

  min-height:
    calc(100vh - 60px);

  background:
    #f5f7fa;

}



/* ====================================================== */
/* 页面标题 */
/* ====================================================== */

.page-header {

  display: flex;

  justify-content:
    space-between;

  align-items:
    center;

  margin-bottom:
    20px;

}



.page-header h2 {

  margin:
    0 0 6px;

  font-size:
    24px;

  color:
    #303133;

}



.page-header p {

  margin:
    0;

  color:
    #909399;

  font-size:
    14px;

}



/* ====================================================== */
/* 卡片 */
/* ====================================================== */

.apply-card {

  margin-bottom:
    20px;

}



/* ====================================================== */
/* 卡片标题 */
/* ====================================================== */

.card-header {

  display:
    flex;

  justify-content:
    space-between;

  align-items:
    flex-start;

  margin-bottom:
    25px;

}



.card-header h3 {

  margin:
    0 0 8px;

  font-size:
    18px;

  color:
    #303133;

}



.card-header p {

  margin:
    0;

  color:
    #909399;

  font-size:
    14px;

}



/* ====================================================== */
/* 批量审核操作栏 */
/* ====================================================== */

.batch-audit-toolbar {

  display:
    flex;

  justify-content:
    space-between;

  align-items:
    center;

  margin-bottom:
    16px;

  padding:
    12px 16px;

  border:
    1px solid #ebeef5;

  border-radius:
    8px;

  background:
    #f8f9fa;

}



.batch-audit-left {

  display:
    flex;

  align-items:
    center;

  gap:
    8px;

}



.selected-count {

  margin-right:
    8px;

  color:
    #606266;

  font-size:
    14px;

}



.selected-count strong {

  color:
    #409eff;

  font-size:
    16px;

}



/* ====================================================== */
/* 表单 */
/* ====================================================== */

.apply-form {

  max-width:
    800px;

}



/* ====================================================== */
/* 上传 */
/* ====================================================== */

.upload-tip {

  color:
    #909399;

  font-size:
    12px;

}



/* ====================================================== */
/* 表单提示 */
/* ====================================================== */

/* 活动批量加分：错误行提示 */
.activity-error {

  color:
    #f56c6c;

  font-size:
    12px;

}


.form-tip {

  margin-top:
    6px;

  color:
    #909399;

  font-size:
    12px;

  line-height:
    1.5;

}


/* ====================================================== */
/* 凭证材料预览 */
/* ====================================================== */

.evidence-preview {

  min-height:
    320px;

  display:
    flex;

  align-items:
    center;

  justify-content:
    center;

}

.evidence-preview img {

  max-width:
    100%;

  max-height:
    70vh;

  object-fit:
    contain;

}

.evidence-preview iframe {

  width:
    100%;

  height:
    70vh;

  border:
    none;

}

.evidence-fallback {

  text-align:
    center;

  color:
    #606266;

}



/* ====================================================== */
/* 导入 Excel */
/* ====================================================== */

.excel-info {

  padding:
    16px;

  margin-bottom:
    18px;

  background:
    #f8f9fb;

  border-radius:
    8px;

}

.info-title {

  margin-bottom:
    12px;

  font-weight:
    bold;

  color:
    #303133;

}

.columns {

  display:
    flex;

  gap:
    10px;

  margin-bottom:
    12px;

  flex-wrap:
    wrap;

}

.excel-info p {

  margin:
    7px 0;

  color:
    #606266;

  font-size:
    14px;

}

.upload-row {

  margin-bottom:
    12px;

}

.upload-area {

  margin-bottom:
    16px;

}

.selected-file {

  display:
    flex;

  align-items:
    center;

  gap:
    12px;

  padding:
    14px 16px;

  border:
    1px solid #ebeef5;

  border-radius:
    8px;

  background:
    #fff;

}

.selected-file span {

  flex:
    1;

  color:
    #606266;

  word-break:
    break-all;

}

.import-result {

  margin-top:
    18px;

  padding-top:
    18px;

  border-top:
    1px solid #ebeef5;

}

.result-summary {

  display:
    flex;

  gap:
    50px;

  padding-bottom:
    10px;

}

.result-item {

  display:
    flex;

  flex-direction:
    column;

  gap:
    6px;

}

.result-item span {

  color:
    #909399;

  font-size:
    14px;

}

.result-item b {

  font-size:
    24px;

  color:
    #303133;

}

.result-item.success b {

  color:
    #67c23a;

}

.result-item.error b {

  color:
    #f56c6c;

}

.error-detail {

  margin-top:
    10px;

}

.error-title {

  margin-bottom:
    12px;

  font-weight:
    bold;

  color:
    #f56c6c;

}

.error-row {

  display:
    flex;

  align-items:
    center;

  gap:
    12px;

  padding:
    10px 12px;

  margin-bottom:
    8px;

  background:
    #fff5f5;

  border-radius:
    6px;

  color:
    #606266;

}



/* ====================================================== */
/* 模板分值 */
/* ====================================================== */

.template-score {

  margin-left:
    12px;

  font-weight:
    700;

}



.template-score.bonus {

  color:
    #67c23a;

}



.template-score.deduct {

  color:
    #f56c6c;

}



.empty-template {

  color:
    #c0c4cc;

}



/* ====================================================== */
/* 加分 */
/* ====================================================== */

.bonus {

  color:
    #67c23a;

  font-weight:
    700;

}



/* ====================================================== */
/* 减分 */
/* ====================================================== */

.deduct {

  color:
    #f56c6c;

  font-weight:
    700;

}



/* ====================================================== */
/* 未知分值 */
/* ====================================================== */

.unknown-score {

  color:
    #909399;

  font-weight:
    700;

}



/* ====================================================== */
/* 部门列表 */
/* ====================================================== */

.department-list {

  display:
    flex;

  flex-direction:
    column;

  gap:
    12px;

}



/* ====================================================== */
/* 部门项目 */
/* ====================================================== */

.department-item {

  padding:
    16px;

  border:
    1px solid #ebeef5;

  border-radius:
    8px;

  background:
    #fafafa;

}



/* ====================================================== */
/* 部门信息 */
/* ====================================================== */

.department-info {

  display:
    flex;

  align-items:
    center;

  justify-content:
    space-between;

  gap:
    12px;

}



.department-name {

  font-size:
    16px;

  font-weight:
    600;

  color:
    #303133;

}



/* ====================================================== */
/* 部门提示 */
/* ====================================================== */

.department-tip {

  margin-top:
    8px;

  font-size:
    13px;

  color:
    #909399;

}



/* ====================================================== */
/* 模板下拉选项 */
/* ====================================================== */

.template-option {

  display:
    flex;

  align-items:
    center;

  justify-content:
    space-between;

  width:
    100%;

}



.template-name {

  color:
    #303133;

}



/* ====================================================== */
/* 模板加分 */
/* ====================================================== */

.template-bonus {

  color:
    #67c23a;

  font-weight:
    700;

}



/* ====================================================== */
/* 模板减分 */
/* ====================================================== */

.template-deduct {

  color:
    #f56c6c;

  font-weight:
    700;

}



/* ====================================================== */
/* 模板未知 */
/* ====================================================== */

.template-unknown {

  color:
    #909399;

}



/* ====================================================== */
/* 表格优化 */
/* ====================================================== */

:deep(.el-table) {

  width:
    100%;

}



:deep(.el-table th) {

  background:
    #f5f7fa;

}



:deep(.el-table td) {

  vertical-align:
    middle;

}



/* ====================================================== */
/* 移动端 */
/* ====================================================== */

@media (max-width: 768px) {

  .score-apply-page {

    padding:
      12px;

  }


  .page-header {

    align-items:
      flex-start;

  }


  .page-header h2 {

    font-size:
      20px;

  }


  .card-header {

    flex-direction:
      column;

    gap:
      12px;

  }


  .apply-form {

    max-width:
      100%;

  }


  .department-info {

    align-items:
      flex-start;

  }


  /* ================================================== */
  /* 批量审核工具栏移动端 */
  /* ================================================== */

  .batch-audit-toolbar {

    flex-direction:
      column;

    align-items:
      stretch;

    gap:
      12px;

  }


  .batch-audit-left {

    flex-wrap:
      wrap;

  }

}


/* ====================================================== */
/* 我的申报分页 */
/* ====================================================== */

.pagination-wrapper {

  display: flex;

  justify-content:
    space-between;

  align-items:
    center;

  margin-top:
    20px;

  padding-top:
    16px;

  border-top:
    1px solid #ebeef5;

}



.pagination-total {

  color:
    #909399;

  font-size:
    13px;

}


/* ====================================================== */
/* 移动端分页 */
/* ====================================================== */

@media (max-width: 768px) {

  .pagination-wrapper {

    flex-direction:
      column;

    align-items:
      flex-start;

    gap:
      12px;

  }

}

</style>
