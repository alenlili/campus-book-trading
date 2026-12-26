<template>
  <div class="chat-trade-sidebar">
    <div class="trade-header">
      <el-icon><Shop /></el-icon> 相关的交易
    </div>

    <div class="trade-list">
      <div class="trade-card" v-for="order in orders" :key="order.id" @click="goToOrder(order.id)">
        <div style="display: flex; gap: 10px; width: 100%;">
          <div class="trade-cover-wrapper">
            <el-image :src="order.coverImage" class="trade-cover" fit="cover" />
            <div class="role-badge" :class="order.buyerId === myUserId ? 'is-buyer' : 'is-seller'">
              {{ order.buyerId === myUserId ? '我是买家' : '我是卖家' }}
            </div>
          </div>

          <div class="trade-info">
            <div class="trade-title text-ellipsis">《{{ order.bookTitle }}》</div>
            <div class="trade-price">￥{{ order.totalAmount }}</div>
            <el-tag size="small" :type="getTradeStatusType(order)" effect="dark" class="trade-status">
              {{ getTradeStatusText(order) }}
            </el-tag>
          </div>
        </div>

        <div class="trade-sn-row">
          <span class="sn-text">单号: {{ order.orderSn }}</span>
          <el-button link type="primary" size="small" @click.stop="copyText(order.orderSn)">
            <el-icon><CopyDocument /></el-icon> 复制
          </el-button>
        </div>
      </div>
    </div>
    <div class="trade-tip">点击卡片可查看订单详情</div>
  </div>
</template>

<script setup>
import {CopyDocument, Shop} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const props = defineProps({
  orders: {
    type: Array,
    default: () => []
  },
  myUserId: {
    type: [Number, String],
    required: true
  }
})

const router = useRouter()

// 跳转到订单详情页
const goToOrder = (id) => {
  const { href } = router.resolve(`/order/${id}`)
  window.open(href, '_blank')
}

// 解析右侧交易卡片的状态文案
const getTradeStatusText = (order) => {
  if (order.orderStatus === 3) return '已取消'
  if (order.orderStatus === 0 && order.payStatus === 0) return '待付款'
  if (order.orderStatus === 0) {
    return order.deliveryMethod === 1 ? '待面交' : '待发货'
  }
  if (order.orderStatus === 1) return '待收货'
  if (order.orderStatus === 2) return '已完成'
  return '状态异常'
}

// 解析对应的 Element-Plus Tag 颜色主题
const getTradeStatusType = (order) => {
  if (order.orderStatus === 3) return 'info'
  if (order.orderStatus === 0 && order.payStatus === 0) return 'danger' // 未付款红色高亮
  if (order.orderStatus === 0) return 'primary' // 蓝色
  if (order.orderStatus === 1) return 'warning' // 橙色
  if (order.orderStatus === 2) return 'success' // 绿色
  return 'info'
}

const copyText = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('订单号已复制到剪贴板')
  } catch (e) {
    ElMessage.error('复制失败，请手动复制')
  }
}
</script>

<style scoped>
.chat-trade-sidebar { width: 240px; background: #fff; border-left: 1px solid #ebeef5; display: flex; flex-direction: column; }
.trade-header { padding: 15px; font-weight: bold; font-size: 14px; color: #303133; border-bottom: 1px solid #ebeef5; display: flex; align-items: center; gap: 5px; }
.trade-list { flex: 1; overflow-y: auto; padding: 10px; }
.trade-card {
  display: flex; flex-direction: column; gap: 10px; padding: 10px;
  border: 1px solid #ebeef5; border-radius: 6px; margin-bottom: 10px;
  cursor: pointer; transition: 0.2s; background: #fafafa;
}
.trade-sn-row {
  padding-top: 8px; border-top: 1px dashed #ebeef5; width: 100%;
  font-size: 12px; color: #606266; display: flex;
  justify-content: space-between; align-items: center;
}
.sn-text { font-family: monospace; }
.trade-card:hover { border-color: #409EFF; background: #fff; box-shadow: 0 2px 8px rgba(0,0,0,0.05); }

/* 订单卡片图片包装与身份角标 */
.trade-cover-wrapper { position: relative; width: 55px; height: 75px; flex-shrink: 0; }
.trade-cover { width: 100%; height: 100%; border-radius: 4px; }
.role-badge {
  position: absolute; top: 0; left: 0; font-size: 10px; padding: 2px 4px;
  border-radius: 4px 0 4px 0; color: #fff; font-weight: bold;
  transform: scale(0.85); transform-origin: top left; z-index: 1;
}
.role-badge.is-buyer { background-color: #e6a23c; }
.role-badge.is-seller { background-color: #67c23a; }

.trade-info { flex: 1; min-width: 0; display: flex; flex-direction: column; justify-content: space-between; }
.trade-title { font-size: 13px; color: #303133; font-weight: 500; }
.trade-price { font-size: 14px; color: #f56c6c; font-weight: bold; margin: 4px 0; }
.trade-status { align-self: flex-start; }
.trade-tip { text-align: center; padding: 10px; font-size: 12px; color: #909399; background: #f8f9fa; border-top: 1px solid #ebeef5; }
.text-ellipsis { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
</style>
