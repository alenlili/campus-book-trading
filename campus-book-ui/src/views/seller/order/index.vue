<template>
  <div class="seller-order-container">
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="queryParams" class="filter-form">
        <el-form-item label="订单编号">
          <el-input v-model="queryParams.orderSn" placeholder="输入完整或部分单号" clearable @keyup.enter="fetchOrderList" />
        </el-form-item>
        <el-form-item label="履约状态">
          <el-select v-model="queryParams.orderStatus" placeholder="全部状态" clearable style="width: 130px;">
            <el-option label="待处理(含未付款)" :value="0" />
            <el-option label="已发货/待收货" :value="1" />
            <el-option label="已完成" :value="2" />
            <el-option label="已取消" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchOrderList">
            <el-icon><Search /></el-icon> 检索订单
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card" style="margin-top: 15px;">
      <el-table :data="orderList" v-loading="loading" border stripe>

        <el-table-column label="商品快照" min-width="220">
          <template #default="{ row }">
            <div style="display: flex; align-items: center; gap: 12px;">
              <el-image
                  :src="row.coverImage ? (row.coverImage) : ''"
                  style="width: 50px; height: 65px; border-radius: 4px; flex-shrink: 0;" fit="cover"
              />
              <div style="display: flex; flex-direction: column; justify-content: center;">
                <div style="font-weight: bold; color: #303133; font-size: 14px; margin-bottom: 4px; line-height: 1.2;">
                  {{ row.bookTitle || '未知商品' }} <span v-if="row.stockQuantity > 1">× {{ row.stockQuantity }}</span>
                </div>
                <div style="font-size: 12px; color: #909399; font-family: monospace;">
                  SN: {{ row.orderSn }}
                </div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="买家信息" width="150" align="center">
          <template #default="{ row }">
            <div style="display: flex; flex-direction: column; align-items: center; gap: 4px;">
              <el-avatar :size="30" :src="row.buyerAvatar ? (row.buyerAvatar) : '/avatar.svg'" />
              <span style="font-size: 13px;">{{ row.buyerNickname || '未知买家' }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="实收金额" width="110" align="center">
          <template #default="{ row }">
            <div style="color: #f56c6c; font-weight: bold;">￥{{ (row.totalAmount || 0).toFixed(2) }}</div>
            <div style="font-size: 12px; color: #909399;" v-if="row.freightFee > 0">(含运费￥{{ row.freightFee }})</div>
          </template>
        </el-table-column>

        <el-table-column label="交付方式" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.deliveryMethod === 2 ? 'success' : (row.deliveryMethod === 1 ? 'warning' : 'primary')" effect="plain">
              {{ row.deliveryMethod === 2 ? '虚拟交付' : (row.deliveryMethod === 1 ? '线下面交' : '快递发货') }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="当前状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.orderStatus === 3" type="info">交易取消</el-tag>
            <el-tag v-else-if="row.orderStatus === 0 && row.payStatus === 0" type="danger">等待付款</el-tag>
            <el-tag v-else-if="row.orderStatus === 0 && row.payStatus === 1" type="warning" effect="dark">待发货/履约</el-tag>
            <el-tag v-else-if="row.orderStatus === 1" type="primary">已发货</el-tag>
            <el-tag v-else-if="row.orderStatus === 2" type="success">已完成</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作台" width="220" fixed="right" align="center">
          <template #default="{ row }">
            <div class="action-btn-group">

                <el-button size="small" type="info" plain @click="openDetail(row.id)">
                   订单详情
                </el-button>

              <el-button
                  v-if="row.orderStatus === 0 && row.payStatus === 1 && row.deliveryMethod === 0"
                  size="small" type="primary" @click="openDeliveryDialog(row)">
                立即发货
              </el-button>

              <el-button
                  v-if="row.orderStatus === 0 && row.payStatus === 1 && row.deliveryMethod === 1"
                  size="small" type="primary" plain @click="ElMessage.info('请通过私信与买家确认面交时间')">
                提醒面交
              </el-button>

              <template v-if="row.orderStatus >= 1 || row.orderStatus === 3 || (row.orderStatus === 0 && row.payStatus === 1)">
                <el-button
                    v-if="!row.hasPendingAppeal"
                    size="small" type="danger" plain @click="openAppeal(row.id)">
                  交易申诉
                </el-button>
                <el-button v-else size="small" type="warning" disabled>
                  申诉处理中
                </el-button>
              </template>

              <el-button
                  v-if="row.orderStatus === 0"
                  size="small" type="info" text @click="handleCancelOrder(row)">
                关闭订单
              </el-button>

            </div>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
        <el-pagination
            background layout="total, prev, pager, next"
            :total="total" :page-size="queryParams.pageSize"
            v-model:current-page="queryParams.pageNum" @current-change="fetchOrderList"
        />
      </div>
    </el-card>

    <el-dialog v-model="deliveryDialogVisible" title="发货物流录入" width="400px" center destroy-on-close>
      <el-form :model="deliveryForm" label-width="80px" label-position="left">
        <el-form-item label="快递公司" required>
          <el-select v-model="deliveryForm.company" filterable allow-create default-first-option placeholder="请选择或输入" style="width: 100%;">
            <el-option label="顺丰速运" value="顺丰速运" />
            <el-option label="京东物流" value="京东物流" />
            <el-option label="中通快递" value="中通快递" />
            <el-option label="圆通速递" value="圆通速递" />
            <el-option label="中国邮政 (平邮)" value="中国邮政" />
          </el-select>
        </el-form-item>
        <el-form-item label="运单号码" required>
          <el-input v-model="deliveryForm.trackNum" placeholder="请输入快递单号" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deliveryDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitDelivery" style="width: 120px;" :loading="actionLoading">确认发货</el-button>
      </template>
    </el-dialog>

    <FeedbackDialog
        v-model="appealVisible"
        :type="2"
        :targetId="currentAppealOrderId"
        @success="handleAppealSuccess"
    />

    <SellerOrderDetailModal ref="detailModalRef" />

  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import FeedbackDialog from "@/components/FeedbackDialog.vue"
import SellerOrderDetailModal from "@/views/seller/order/SellerOrderDetailModal.vue";

const queryParams = ref({ orderSn: '', orderStatus: null, pageNum: 1, pageSize: 10 })
const orderList = ref([])
const total = ref(0)
const loading = ref(false)
const actionLoading = ref(false)

const deliveryDialogVisible = ref(false)
const currentDeliveryOrderId = ref(null)
const deliveryForm = ref({ company: '', trackNum: '' })

const appealVisible = ref(false)
const currentAppealOrderId = ref(null)


const detailModalRef = ref(null)

const openDetail = (orderId) => {
  detailModalRef.value.open(orderId)
}

const fetchOrderList = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/seller/order/list', { params: queryParams.value })
    if (res.code === 200) {
      orderList.value = res.data.records
      total.value = res.data.total
    }
  } finally {
    loading.value = false
  }
}

const openDeliveryDialog = (row) => {
  currentDeliveryOrderId.value = row.id
  deliveryForm.value = { company: '', trackNum: '' }
  deliveryDialogVisible.value = true
}

const submitDelivery = async () => {
  if (!deliveryForm.value.company || !deliveryForm.value.trackNum) {
    return ElMessage.warning('请将物流信息填写完整')
  }
  actionLoading.value = true
  try {
    const res = await request.put(`/system/order/deliver/${currentDeliveryOrderId.value}`, {
      trackingNumber: `${deliveryForm.value.company} - ${deliveryForm.value.trackNum}`
    })
    if (res.code === 200) {
      ElMessage.success('发货成功，已通过系统私信通知买家')
      deliveryDialogVisible.value = false
      fetchOrderList()
    }
  } finally {
    actionLoading.value = false
  }
}

const handleCancelOrder = (row) => {
  ElMessageBox.prompt('请输入关闭订单的原因（将通知买家）：', '关闭订单', {
    confirmButtonText: '确定关闭',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '原因不能为空',
    type: 'warning'
  }).then(async ({ value }) => {
    // 库存回滚和通知由取消订单接口统一处理。
    const res = await request.put(`/system/order/cancel/${row.id}`, { reason: value })
    if (res.code === 200) {
      ElMessage.success('订单已关闭，库存已回滚')
      fetchOrderList()
    }
  }).catch(() => {})
}

const openAppeal = (orderId) => {
  currentAppealOrderId.value = orderId
  appealVisible.value = true
}

const handleAppealSuccess = () => {
  ElMessage.success('申诉材料已提交平台仲裁')
  fetchOrderList()
}

onMounted(() => {
  fetchOrderList()
})
</script>

<style scoped>
.filter-form {
  margin-bottom: -18px;
}
.action-btn-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: center;
}
.action-btn-group .el-button {
  margin-left: 0;
  width: 100px;
}
</style>
