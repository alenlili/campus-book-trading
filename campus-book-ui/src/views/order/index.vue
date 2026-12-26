<template>
  <div class="order-container">
    <el-card class="order-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span style="font-size: 18px; font-weight: bold;">🧾 我的交易管理</span>
        </div>
      </template>

      <el-tabs v-model="activeRole" @tab-change="handleTabChange" class="role-tabs">
        <el-tab-pane label="我买到的" name="buyer">
          <div v-loading="loading">
            <OrderManagePanel type="bought" :orders="orderList" @hide-order="handleHideOrder" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="我卖出的" name="seller">
          <div v-loading="loading">
            <OrderManagePanel type="sold" :orders="orderList" @hide-order="handleHideOrder" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getOrderList } from '@/api/order'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import OrderManagePanel from '@/components/profile/OrderManagePanel.vue'

const route = useRoute()
const router = useRouter()
const activeRole = ref(route.query.role === 'seller' ? 'seller' : 'buyer')
const orderList = ref([])
const loading = ref(false)

onMounted(() => {
  fetchOrders()
})

const handleTabChange = () => {
  router.replace({ path: '/order', query: { role: activeRole.value } })
  fetchOrders()
}

const fetchOrders = async () => {
  loading.value = true
  try {
    const res = await getOrderList(activeRole.value)
    orderList.value = res.data
  } catch (error) {
    ElMessage.error('获取订单列表失败')
  } finally {
    loading.value = false
  }
}

const handleHideOrder = (orderId) => {
  ElMessageBox.confirm('移除后该订单将不再显示在列表中，确认移除？', '移除订单').then(async () => {
    try {
      await request.put(`/system/order/hide/${orderId}`)
      ElMessage.success('订单已移除')
      fetchOrders()
    } catch (e) {}
  }).catch(() => {})
}
</script>

<style scoped>
.order-container {
  padding: 10px;
}
.order-card {
  border-radius: 8px;
  min-height: 600px;
}
.role-tabs {
  margin-top: 10px;
}
</style>
