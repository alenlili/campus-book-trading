<template>
  <el-dialog v-model="visible" title="收银台" width="min(400px, 94vw)" center
             destroy-on-close :close-on-click-modal="false" :show-close="!busy"
             :close-on-press-escape="!busy" @close="stopTimer">
    <div class="cashier-content">
      <div class="amount-board">
        <div class="label">
          {{ freight ? '补交运费' : '应付金额' }}
          <span v-if="!freight" class="time-danger">剩余 {{ countdown }}</span>
        </div>
        <div class="amount"><span class="currency">￥</span>{{ Number(bill.amount).toFixed(2) }}</div>
        <div v-if="!freight" class="order-info">共 {{ bill.count }} 笔订单</div>
      </div>
      <div v-if="bill.sandbox && freight">此订单暂不支持补交运费</div>
      <div v-else-if="bill.url">
        <a :href="bill.url" target="_blank" rel="noopener noreferrer">前往支付宝付款 ↗</a>
      </div>
      <div v-else-if="bill.sandbox && bill.count > 1">合并付款后不可单独取消。</div>
    </div>
    <template #footer>
      <el-button @click="visible = false" :disabled="busy">关闭</el-button>
      <el-button v-if="!(bill.sandbox && freight)" type="primary" :loading="busy" @click="submit">
        {{ bill.url ? '查看付款结果' : bill.sandbox ? '支付宝付款' : '确认付款' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { checkout, paymentMode, payFreight, payOrders, getOrderDetail } from '@/api/order'

const emit = defineEmits(['success', 'timeout'])
const visible = ref(false)
const busy = ref(false)
const bill = ref({})
const freight = ref(false)
const remaining = ref(0)
const countdown = computed(() => [Math.floor(remaining.value / 60), remaining.value % 60]
  .map(n => String(n).padStart(2, '0')).join(':'))
let payload
let timer
const stopTimer = () => clearInterval(timer)
onUnmounted(stopTimer)

const open = async data => {
  if (busy.value) return
  busy.value = true
  stopTimer()
  try {
    payload = data
    freight.value = data.mode === 'freight'
    if (freight.value) {
      bill.value = { ...(await paymentMode()).data, amount: data.amount }
    } else {
      bill.value = (await checkout(data.orderIds)).data
      const end = Date.now() + bill.value.remainingMs
      const tick = () => {
        remaining.value = Math.max(0, Math.ceil((end - Date.now()) / 1000))
        if (!remaining.value && !busy.value) {
          stopTimer()
          visible.value = false
          ElMessage.warning('付款时间已结束，请在订单中查看最终状态')
          emit('timeout')
        }
      }
      tick()
      timer = setInterval(tick, 1000)
    }
    visible.value = true
  } catch {
    emit('timeout')
  } finally {
    busy.value = false
  }
}

const submit = async () => {
  if (busy.value) return
  busy.value = true
  try {
    if (bill.value.sandbox) {
      if (freight.value) return
      if (!bill.value.url) {
        const next = (await checkout(payload.orderIds, true)).data
        if (next.count !== bill.value.count || next.amount !== bill.value.amount || !next.url) {
          ElMessage.warning('账单已变更，请重新打开收银台确认')
          visible.value = false
          return
        }
        bill.value = next
        return
      }
      // 同一张支付单的订单在一个事务内入账，查询首笔即可。
      const order = (await getOrderDetail(payload.orderIds[0])).data
      if (order.payStatus !== 1) {
        ElMessage.info('尚未收到付款确认，请稍后再查')
        return
      }
    } else if (freight.value) {
      await payFreight(payload.orderId, payload.extMsgId)
    } else {
      await payOrders(payload.orderIds)
    }
    ElMessage.success('付款成功')
    visible.value = false
    emit('success')
  } catch {
    // 请求拦截器已展示服务端提示，保留收银台供再次查询。
  } finally {
    busy.value = false
  }
}

defineExpose({ open })
</script>

<style scoped>
.cashier-content {
  padding: 10px 20px;
}
.amount-board {
  text-align: center;
  background: #fafafa;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 10px;
}
.amount-board .label {
  font-size: 13px;
  color: #909399;
}
.time-danger {
  color: #f56c6c;
  font-weight: bold;
  font-family: monospace;
  font-size: 15px;
  margin-left: 5px;
}
.amount-board .amount {
  color: #f56c6c;
  font-size: 36px;
  font-weight: bold;
  margin: 10px 0;
}
.amount-board .currency {
  font-size: 20px;
  margin-right: 2px;
}
.order-info {
  font-size: 12px;
  color: #606266;
}
a {
  color: #1677ff;
  font-weight: bold;
}
</style>
