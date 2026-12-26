<template>
  <div class="admin-order-container">
    <el-card shadow="never">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="订单号">
          <el-input v-model="queryParams.orderSn" placeholder="SN码" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.orderStatus" placeholder="全部" clearable>
            <el-option label="待付款" :value="4" /> <el-option label="待履约" :value="0" />
            <el-option label="待收货" :value="1" />
            <el-option label="已完成" :value="2" />
            <el-option label="已取消" :value="3" />
          </el-select>
        </el-form-item>
        <el-button type="primary" @click="handleSearch">检索交易</el-button>
      </el-form>

      <el-table :data="orderList" v-loading="loading" border stripe style="margin-top: 15px;">
        <el-table-column prop="orderSn" label="订单编号" width="180" />
        <el-table-column prop="bookTitle" label="书籍名称" min-width="150" />


        <el-table-column label="交易双方" width="200">
          <template #default="{ row }">
            <div style="display: flex; flex-direction: column; gap: 4px;">
              <div style="font-size: 13px;">
                <el-tag size="small" type="info">买</el-tag> {{ row.buyerNickname }}
                <span style="color: #909399; font-size: 11px;">(ID:{{row.buyerId}})</span>
              </div>
              <div style="font-size: 13px;">
                <el-tag size="small" type="success">卖</el-tag> {{ row.sellerNickname }}
                <span style="color: #909399; font-size: 11px;">(ID:{{row.sellerId}})</span>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="交付方式" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.deliveryMethod === 0" size="small" effect="plain" type="primary">快递</el-tag>
            <el-tag v-else-if="row.deliveryMethod === 1" size="small" effect="plain" type="warning">面交</el-tag>
            <el-tag v-else-if="row.deliveryMethod === 2" size="small" effect="plain" type="success">虚拟</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>

        <el-table-column label="实付总额" width="120">
          <template #default="{ row }">
            <b style="color: #f56c6c;">￥{{ row.totalAmount }}</b>
            <div style="font-size: 11px; color: #909399;">(含运费:￥{{ row.freightFee }})</div>
          </template>
        </el-table-column>

        <el-table-column label="支付状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.payStatus === 1 ? 'success' : 'info'">{{ row.payStatus === 1 ? '已支付' : '待支付' }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="订单状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.orderStatus === 3" type="info">已关闭</el-tag>
            <el-tag v-else-if="row.orderStatus === 0 && row.payStatus === 0" type="danger">待付款</el-tag>
            <el-tag v-else-if="row.orderStatus === 0" type="primary">待发货</el-tag>
            <el-tag v-else-if="row.orderStatus === 1" type="warning">待收货</el-tag>
            <el-tag v-else-if="row.orderStatus === 2" type="success">已完成</el-tag>
            <el-tag v-else type="info">未知</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="140" fixed="right" align="center">
          <template #default="{ row }">
            <div style="display: flex; justify-content: center; align-items: center; gap: 10px;">
              <el-button link type="primary" @click="detailModalRef.open(row.id)">详情</el-button>

              <el-button
                  v-if="row.orderStatus === 0 && row.payStatus === 0"
                  link
                  type="danger"
                  @click="handleForceCancel(row)"
              >强制取消</el-button>

              <span v-else-if="row.orderStatus === 3" style="color: #909399; font-size: 12px;">已终止</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="取消详情" min-width="180">
          <template #default="{ row }">
            <div v-if="row.orderStatus === 3">
              <el-tag size="small" :type="row.cancelType === 2 ? 'danger' : 'info'">
                {{ row.cancelType === 2 ? '后台干预' : (row.cancelType === 0 ? '买家撤销' : '卖家关闭') }}
              </el-tag>
              <div style="font-size: 12px; color: #909399; margin-top: 5px;">
                原因：{{ row.cancelReason }}
              </div>
              <div style="font-size: 11px; color: #c0c4cc;">
                时间：{{ row.cancelTime }}
              </div>
            </div>
            <span v-else>-</span>
          </template>
        </el-table-column>

      </el-table>

      <div class="table-pagination" v-if="total > 0">
        <el-pagination
            background
            layout="total, prev, pager, next"
            :total="total"
            :page-size="queryParams.pageSize"
            v-model:current-page="queryParams.pageNum"
            @current-change="fetchOrderList"
        />
      </div>
    </el-card>
  </div>

  <AdminOrderDetailModal ref="detailModalRef" />
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import {Download, Location, Van} from "@element-plus/icons-vue";
import AdminOrderDetailModal from "@/components/AdminOrderDetailModal.vue";

const loading = ref(false)
const orderList = ref([])
const total = ref(0)
const queryParams = ref({ orderSn: '', orderStatus: null, pageNum: 1, pageSize: 10 })
const detailModalRef = ref(null)

const fetchOrderList = async () => {
  loading.value = true
  const res = await request.get('/system/admin/order/list', { params: queryParams.value })
  orderList.value = res.data.records
  total.value = res.data.total
  loading.value = false
}

const handleSearch = () => {
  queryParams.value.pageNum = 1
  fetchOrderList()
}

const handleForceCancel = async (row) => {
  try {
    // 取消原因会展示给买卖双方。
    const { value } = await ElMessageBox.prompt(
        `请填写订单 ${row.orderSn} 的取消原因，买卖双方均可查看。`,
        '取消订单',
        {
          confirmButtonText: '确认取消',
          cancelButtonText: '暂不处理',
          type: 'error',
          inputPattern: /\S+/,
          inputErrorMessage: '取消原因不能为空'
        }
    )

    await request.put(`/system/admin/order/forceCancel/${row.id}`, {
      reason: value
    })

    ElMessage.success('订单已取消')
    fetchOrderList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败或网络异常')
  }
}

onMounted(fetchOrderList)
</script>

<style scoped>
.table-pagination { display: flex; justify-content: flex-end; margin-top: 18px; }
</style>
