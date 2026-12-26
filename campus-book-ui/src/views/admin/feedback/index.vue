<template>
  <div class="admin-feedback">
    <el-card shadow="never">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="全部反馈" name="all" />
        <el-tab-pane label="入驻申请" :name="1" />
        <el-tab-pane label="订单申诉" :name="2" />
        <el-tab-pane label="留言举报" :name="3" />
        <el-tab-pane label="评价举报" :name="4" />
        <el-tab-pane label="动态举报" :name="5" /> <el-tab-pane label="其他反馈" :name="0" />
      </el-tabs>

      <el-table :data="list" v-loading="loading" border stripe style="margin-top: 15px;">
        <el-table-column prop="userId" label="提交者ID" width="100" />
        <el-table-column label="类型" width="130">
          <template #default="{ row }">
            <el-tag v-if="row.type === 1" type="warning">商家申请</el-tag>
            <el-tag v-else-if="row.type === 2" type="danger">订单申诉</el-tag>
            <el-tag v-else-if="row.type === 3" type="danger" effect="dark">留言举报</el-tag>
            <el-tag v-else-if="row.type === 4" type="danger" effect="dark">评价举报</el-tag>
            <el-tag v-else-if="row.type === 5" type="danger" effect="dark" color="#8b0000">动态举报</el-tag> <el-tag v-else type="info">普通建议</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="举报理由 & 原文溯源" min-width="280">
          <template #default="{ row }">
            <div style="font-size: 14px; color: #303133; line-height: 1.5;">
              {{ row.content }}
            </div>

            <div
                v-if="row.type === 3"
                style="margin-top: 10px; padding: 10px; background-color: #fdf2f2; border-radius: 6px; border-left: 4px solid #f56c6c;"
            >
              <div style="font-size: 12px; font-weight: bold; color: #f56c6c; margin-bottom: 6px; display: flex; align-items: center; justify-content: space-between;">
                <div style="display: flex; align-items: center;">
                  <el-icon style="margin-right: 4px;"><Search /></el-icon>
                  被举报留言
                  <el-tag
                      v-if="row.targetComment"
                      size="small"
                      :type="row.targetComment.targetType === 1 ? 'primary' : 'warning'"
                      effect="plain"
                      style="margin-left: 8px; transform: scale(0.9);"
                  >
                    {{ row.targetComment.targetType === 1 ? '来自商品' : '来自动态' }}
                  </el-tag>
                </div>

                <el-button
                    v-if="row.targetComment"
                    link type="primary"
                    size="small"
                    @click="openThreadModal(row.targetId)"
                >
                  查看完整上下文
                </el-button>
              </div>
              <div style="font-size: 13px; color: #606266; word-break: break-all;">
                {{ row.targetContent }}
              </div>
            </div>

            <div v-if="row.type === 4" style="margin-top: 10px;">
              <el-button
                  v-if="row.targetReview"
                  size="small"
                  type="danger"
                  plain
                  @click="openReviewModal(row.targetReview)"
              >
                <el-icon style="margin-right: 4px;"><Search /></el-icon> 查看被举报的评价详情
              </el-button>
              <div v-else style="color: #f56c6c; font-size: 12px; margin-top: 5px;">
                🚫 该评价已被删除或不存在
              </div>
            </div>

            <div
                v-if="row.type === 5"
                style="margin-top: 10px; padding: 10px; background-color: #f4f4f5; border-radius: 6px; border-left: 4px solid #8b0000;"
            >
              <div style="font-size: 12px; font-weight: bold; color: #8b0000; margin-bottom: 6px; display: flex; align-items: center; justify-content: space-between;">
                <div style="display: flex; align-items: center;">
                  <el-icon style="margin-right: 4px;"><WarningFilled /></el-icon>
                  被举报违规动态
                </div>

                <el-button
                    link type="primary"
                    size="small"
                    @click="openPostModal(row.targetId)"
                >
                  <el-icon style="margin-right: 4px;"><Search /></el-icon> 审阅完整动态
                </el-button>
              </div>

              <div style="font-size: 13px; color: #606266; word-break: break-all; white-space: pre-wrap;">
                {{ row.targetContent }}
              </div>
            </div>

          </template>
        </el-table-column>

        <el-table-column label="附件材料" width="150">
          <template #default="{ row }">
            <div v-if="row.images" style="display: flex; gap: 5px;">
              <PrivateAttachment v-for="(_, idx) in row.images.split(',')" :key="idx"
                                 :feedback-id="row.id" :index="idx" />
            </div>
            <span v-else style="color: #909399;">无附件</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusMap[row.status].type">{{ statusMap[row.status].text }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" type="primary" size="small" @click="openHandleDialog(row)">处理</el-button>
            <span v-else style="color: #909399; font-size: 12px;">回复：{{ row.adminReply || '无' }}</span>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
        <el-pagination
            background
            layout="prev, pager, next"
            :total="total"
            v-model:current-page="queryParams.pageNum"
            @current-change="fetchData"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" title="反馈/申请处理" width="450px">
      <el-form label-width="80px">
        <el-form-item label="处理结果">
          <el-radio-group v-model="handleForm.status" @change="handleStatusChange">
            <el-radio :value="1">通过 / 解决</el-radio>
            <el-radio :value="2">驳回 / 忽略</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="官方回复">
          <el-input v-model="handleForm.adminReply" type="textarea" :rows="3" placeholder="请输入给用户的反馈结果..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitHandle">提交处理</el-button>
      </template>
    </el-dialog>

    <LightReviewModal ref="lightReviewRef" />
    <CommentThreadModal ref="threadModalRef" />
    <AdminPostDetailModal ref="postModalRef" />
  </div>
</template>

<script setup>
import PrivateAttachment from '@/components/PrivateAttachment.vue'
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import { Search, WarningFilled } from '@element-plus/icons-vue'
import LightReviewModal from '@/components/LightReviewModal.vue'
import CommentThreadModal from "@/components/CommentThreadModal.vue"
import AdminPostDetailModal from "@/components/AdminPostDetailModal.vue";

const lightReviewRef = ref(null)

const openReviewModal = (reviewObj) => {
  if (lightReviewRef.value) {
    lightReviewRef.value.open(reviewObj)
  }
}

const loading = ref(false)
const list = ref([])
const total = ref(0)
const activeTab = ref('all')
const queryParams = ref({ type: null, status: null, pageNum: 1, pageSize: 10 })
const statusMap = {
  0: { text: '待处理', type: 'info' },
  1: { text: '已通过', type: 'success' },
  2: { text: '已驳回', type: 'danger' }
}

const handleTabChange = (val) => {
  queryParams.value.type = val === 'all' ? null : Number(val)
  queryParams.value.pageNum = 1
  fetchData()
}

const threadModalRef = ref(null)

const openThreadModal = (commentId) => {
  if (threadModalRef.value) {
    threadModalRef.value.open(commentId)
  }
}

// 省略空筛选项，保留值为 0 的有效状态。
const getValidParams = () => {
  const params = {}
  for (const key in queryParams.value) {
    if (queryParams.value[key] !== '' && queryParams.value[key] !== null) {
      params[key] = queryParams.value[key]
    }
  }
  return params
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/admin/feedback/list', { params: getValidParams() })
    list.value = res.data.records || res.data
    total.value = res.data.total || 0
  } catch (error) {
    ElMessage.error('数据加载异常')
  } finally {
    loading.value = false
  }
}

const dialogVisible = ref(false)
const currentRowId = ref(null)
const handleForm = ref({
  status: 1,
  adminReply: ''
})

const currentRowType = ref(null)

const generateDefaultReply = (type, status) => {
  if (status === 1) {
    switch (type) {
      case 1: return '您的资质审核已通过，一手商家特权已下发。'
      case 2: return '您的申诉已经受理。已付款或支付中的订单需另行核对款项，本次审核不执行退款。'
      case 3: return '经核实该留言确实存在违规行为，已对其进行屏蔽/封禁处理，感谢您的监督。'
      case 4: return '经核实该评价属于恶意评价，已对其进行隐藏处理，感谢您的监督。'
      case 5: return '经核实，该动态违反社区规定，已移除相关内容。感谢您的反馈。'
      default: return '感谢您的反馈，系统已记录并评估处理。'
    }
  } else {
    switch (type) {
      case 1: return '非常抱歉，您的一手商家入驻申请未能通过审核。请补充完善相关资质材料后重新发起申请。'
      case 2: return '经官方介入核实，您的订单申诉暂不满足强制干预条件，订单将维持原状态，本次申诉予以驳回。'
      case 3: return '感谢您的热心监督！经官方复核，您举报的留言暂未发现明显违规行为，暂不予屏蔽处理。'
      case 4: return '感谢您的反馈！经官方复核，您举报的评价内容暂不构成恶意/违规标准，暂不予隐藏处理。'
      case 5: return '感谢您的监督！经官方详细复核，您举报的动态暂未突破底线，未发现明显违规行为，暂不予强制删除。'
      default: return '您的建议我们已收到并认真评估。由于当前系统规划原因暂无法落实，敬请谅解。'
    }
  }
}

const openHandleDialog = (row) => {
  currentRowId.value = row.id
  currentRowType.value = row.type

  handleForm.value.status = 1
  handleForm.value.adminReply = generateDefaultReply(row.type, 1)

  dialogVisible.value = true
}

// 切换处理结果时重新生成默认回复。
const handleStatusChange = (newStatus) => {
  handleForm.value.adminReply = generateDefaultReply(currentRowType.value, newStatus)
}

const submitHandle = async () => {
  if (!handleForm.value.adminReply) {
    ElMessage.warning('请填写官方回复内容')
    return
  }

  try {
    await request.put(`/system/admin/feedback/handle/${currentRowId.value}`, handleForm.value)
    ElMessage.success('操作成功！')
    dialogVisible.value = false
    fetchData()
  } catch (e) {
    ElMessage.error('处理异常，请重试')
  }
}

const postModalRef = ref(null)

const openPostModal = (postId) => {
  if (postModalRef.value) {
    postModalRef.value.open(postId)
  }
}

onMounted(() => {
  fetchData()
})
</script>
