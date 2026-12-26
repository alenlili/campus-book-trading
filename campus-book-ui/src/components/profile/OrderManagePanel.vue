<template>
  <div class="order-panel">
    <FilterSearchHeader
        v-if="orders.length > 0 || searchKeyword"
        :tabs="orderTabs"
        v-model:activeTab="activeFilter"
        v-model:searchKeyword="searchKeyword"
        searchPlaceholder="搜索书名或订单号..."
    />

    <el-empty v-if="orders.length === 0" :description="emptyText" />
    <el-empty v-else-if="filteredOrders.length === 0" description="没有找到符合条件的订单" />

    <div v-else class="order-manage-list" style="display: flex; flex-direction: column; gap: 15px;">
      <el-card
          shadow="hover"
          v-for="order in pagedOrders"
          :key="order.id"
          class="manage-card clickable-order-card"
          @click="openNewTab('/order/' + order.id)"
      >
        <div style="display: flex; justify-content: space-between; align-items: center;">

          <div style="display: flex; gap: 15px; align-items: center; width: 220px;">
            <el-image :src="order.coverImage" style="width: 50px; height: 70px; border-radius: 4px;" fit="cover"/>
            <div>
              <h4 style="margin: 0 0 5px 0; color: #303133; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 140px;">{{ order.bookTitle }}</h4>
              <span v-if="type === 'bought'" style="color: #f56c6c; font-weight: bold;">实付款: ￥{{ order.totalAmount }}</span>
              <span v-else style="color: #67c23a; font-weight: bold;">预计收入: ￥{{ order.totalAmount }}</span>
            </div>
          </div>

          <div class="time-tracker-box" :class="{ 'is-active': isActiveOrder(order) }">
            <div class="tracker-label">{{ getLatestTimeLabel(order) }}</div>
            <div style="display: flex; align-items: center; gap: 6px;">
              <span v-if="isActiveOrder(order)" class="pulse-dot"></span>
              <span class="tracker-time">{{ getLatestTimeValue(order) }}</span>
            </div>
          </div>

          <div style="display: flex; flex-direction: column; align-items: flex-end; gap: 10px; width: 120px;">
            <el-tag size="small" :type="getOrderStatusType(order)" effect="dark">
              {{ getSmartStatus(order) }}
            </el-tag>
            <el-button v-if="order.orderStatus >= 2" size="small" type="danger" text @click.stop="handleHide(order.id)">
              移除订单
            </el-button>
          </div>

        </div>
      </el-card>
    </div>

    <div class="panel-pagination" v-if="filteredOrders.length > orderPageSize">
      <el-pagination
          background
          layout="total, prev, pager, next"
          :total="filteredOrders.length"
          :page-size="orderPageSize"
          v-model:current-page="orderCurrentPage"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import FilterSearchHeader from '@/components/FilterSearchHeader.vue'
import { useClientPagination } from '@/composables/useListWindow'

const router = useRouter()

const props = defineProps({
  type: { type: String, required: true }, // 'bought' 或 'sold'
  orders: { type: Array, default: () => [] }
})

const emit = defineEmits(['hide-order'])

// 内部独立状态 (互相不干扰)
const activeFilter = ref('all')
const searchKeyword = ref('')

const orderTabs = [
  { label: '全部', value: 'all' },
  { label: '待付款', value: 'unpaid' },
  { label: '待发货', value: 'toship' },
  { label: '待面交', value: 'tomeet' },
  { label: '已发货', value: 'shipped' },
  { label: '已完成', value: 'completed' },
  { label: '已取消', value: 'cancelled' }
]

const emptyText = computed(() => {
  return props.type === 'bought' ? '还没有购买记录，去商城逛逛吧' : '还没有卖出记录'
})

// 买入和卖出订单共用状态筛选。
const filteredOrders = computed(() => {
  let res = props.orders

  if (activeFilter.value !== 'all') {
    res = res.filter(order => {
      const val = activeFilter.value
      if (val === 'unpaid') return order.payStatus === 0 && order.orderStatus === 0
      if (val === 'toship') return order.orderStatus === 0 && order.payStatus === 1 && order.deliveryMethod === 0
      if (val === 'tomeet') return order.orderStatus === 0 && order.payStatus === 1 && order.deliveryMethod === 1
      if (val === 'shipped') return order.orderStatus === 1
      if (val === 'completed') return order.orderStatus === 2
      if (val === 'cancelled') return order.orderStatus === 3
      return true
    })
  }

  if (searchKeyword.value) {
    const kw = searchKeyword.value.toLowerCase()
    res = res.filter(o =>
        (o.bookTitle || '').toLowerCase().includes(kw) ||
        String(o.orderSn || o.order_sn || '').toLowerCase().includes(kw)
    )
  }
  return res
})

const {
  currentPage: orderCurrentPage,
  pageSize: orderPageSize,
  pageList: pagedOrders,
  resetPage: resetOrderPage
} = useClientPagination(filteredOrders, { pageSize: 6 })

watch([activeFilter, searchKeyword, () => props.orders], resetOrderPage)

// --- 订单状态智能判断 ---
const getSmartStatus = (order) => {
  if (order.orderStatus === 3) return '交易取消'
  if (order.payStatus === 0 && order.orderStatus === 0) return '待付款'
  if (order.orderStatus === 0) return order.deliveryMethod === 0 ? '待发货' : '待面交'
  const map = { 1: '已发货/待收货', 2: '交易完成' }
  return map[order.orderStatus] || '未知状态'
}

const getOrderStatusType = (order) => {
  if (order.orderStatus === 3) return 'info'
  if (order.payStatus === 0 && order.orderStatus === 0) return 'danger'
  if (order.orderStatus === 0) return 'primary'
  if (order.orderStatus === 1) return 'warning'
  if (order.orderStatus === 2) return 'success'
  return 'info'
}

// --- 动态时间追踪 ---
const getLatestTimeLabel = (order) => {
  if (order.orderStatus === 3) return '取消时间'
  if (order.orderStatus === 2) return '完成时间'
  if (order.orderStatus === 1) return '发货时间'
  if (order.payStatus === 1 && order.orderStatus === 0) return '付款时间'
  return '下单时间'
}

const getLatestTimeValue = (order) => {
  if (order.orderStatus === 3) return order.cancelTime || order.createTime
  if (order.orderStatus === 2) return order.finishTime || order.createTime
  if (order.orderStatus === 1) return order.sendTime || order.createTime
  if (order.payStatus === 1 && order.orderStatus === 0) return order.payTime || order.createTime
  return order.createTime
}

const isActiveOrder = (order) => {
  return order.orderStatus !== 2 && order.orderStatus !== 3
}

const handleHide = (id) => {
  emit('hide-order', id)
}

const openNewTab = (path) => {
  const routeUrl = router.resolve(path)
  window.open(routeUrl.href, '_blank')
}
</script>

<style scoped>
/* 把主文件里跟订单卡片有关的样式剪切过来 */
.clickable-order-card {
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}
.clickable-order-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.1) !important;
}

.time-tracker-box {
  flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center;
  background: transparent; margin: 0 20px; transition: all 0.3s ease;
}
.tracker-label { font-size: 12px; color: #909399; margin-bottom: 4px; transition: color 0.3s; }
.time-tracker-box.is-active .tracker-label { color: #e6a23c; font-weight: bold; }
.tracker-time { font-size: 13px; color: #606266; font-family: monospace; }

.pulse-dot {
  width: 8px; height: 8px; background-color: #e6a23c; border-radius: 50%;
  display: inline-block; box-shadow: 0 0 0 0 rgba(230, 162, 60, 0.7);
  animation: pulse-dot-anim 1.5s infinite cubic-bezier(0.66, 0, 0, 1);
}
.panel-pagination { display: flex; justify-content: center; margin-top: 18px; }
@keyframes pulse-dot-anim {
  to { box-shadow: 0 0 0 6px rgba(230, 162, 60, 0); }
}
</style>
