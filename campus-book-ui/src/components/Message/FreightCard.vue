<template>
  <div class="freight-card-wrapper" :class="{ 'is-invalid': effectiveStatus !== 0 }"> <div class="card-header">
    <el-icon><Van /></el-icon>
    <span style="margin-left: 5px; font-weight: bold;">补充运费单</span>
    <span class="status-tag">{{ statusText }}</span>
  </div>

    <div class="countdown-section" v-if="effectiveStatus === 0">
      <div class="time-text">距离失效还剩: {{ formattedTimeLeft }}</div>
      <el-progress :percentage="timePercentage" :show-text="false" :stroke-width="4" :color="progressColor" />
    </div>

    <div class="card-footer">
      <template v-if="isMe">
        <el-tooltip :content="canRevoke ? '撤销后卡片立即失效' : '需等待1/3时间后才可撤销'" placement="top">
          <el-button size="small" type="danger" plain :disabled="!canRevoke || effectiveStatus !== 0" @click="handleRevoke" style="width: 100%;">
            {{ canRevoke ? '撤销此卡片' : '暂不可撤销' }}
          </el-button>
        </el-tooltip>
      </template>
      <template v-else>
        <el-button size="small" type="primary" :disabled="effectiveStatus !== 0" @click="handlePay" style="width: 100%;">
          {{ effectiveStatus === 0 ? '支付运费' : (effectiveStatus === 3 ? '已过期' : '已失效') }}
        </el-button>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { Van } from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'

const props = defineProps({ msg: { type: Object, required: true }, myUserId: { type: Number, required: true } })
const emit = defineEmits(['revoke', 'pay'])

const cardData = computed(() => {
  try { return typeof props.msg.extData === 'string' ? JSON.parse(props.msg.extData) : props.msg.extData }
  catch (e) { return { status: 3 } }
})

const isMe = computed(() => props.msg.fromUserId === props.myUserId)

const timeLeft = ref(0)
let timer = null

const localExpired = ref(Date.now() > cardData.value.expireTime)

// 未核销的卡片按本地倒计时显示过期。
const effectiveStatus = computed(() => {
  if (cardData.value.status === 0 && localExpired.value) return 3
  return cardData.value.status
})

const statusText = computed(() => {
  switch (effectiveStatus.value) {
    case 0: return '待支付'; case 1: return '已支付'; case 2: return '已撤销'; case 3: return '已过期'; default: return '未知'
  }
})

const timePercentage = computed(() => {
  if (effectiveStatus.value !== 0) return 0
  const total = cardData.value.expireTime - cardData.value.createTime
  if (total <= 0) return 0
  return Math.max(0, Math.min(100, (timeLeft.value / total) * 100))
})

const progressColor = computed(() => {
  if (timePercentage.value < 20) return '#f56c6c'
  if (timePercentage.value < 50) return '#e6a23c'
  return '#409eff'
})

// 支持时:分:秒的完整格式
const formattedTimeLeft = computed(() => {
  if (timeLeft.value <= 0) return '00:00:00'
  const h = Math.floor(timeLeft.value / 3600000).toString().padStart(2, '0')
  const m = Math.floor((timeLeft.value % 3600000) / 60000).toString().padStart(2, '0')
  const s = Math.floor((timeLeft.value % 60000) / 1000).toString().padStart(2, '0')
  return `${h}:${m}:${s}`
})

// 有效期过去三分之一后再显示撤销入口。
const canRevoke = computed(() => {
  const totalDuration = cardData.value.expireTime - cardData.value.createTime
  const passedTime = Date.now() - cardData.value.createTime
  return passedTime >= (totalDuration / 3)
})

// 倒计时启动器
const startTimer = () => {
  if (effectiveStatus.value !== 0) return
  const updateTimer = () => {
    timeLeft.value = Math.max(0, cardData.value.expireTime - Date.now())
    if (timeLeft.value <= 0) {
      clearInterval(timer)
      localExpired.value = true // 时间一到，触发有效状态变为 3，UI 瞬间变灰
    }
  }
  updateTimer()
  timer = setInterval(updateTimer, 1000)
}

const handleRevoke = () => {
  ElMessageBox.confirm('确定撤销该运费请求吗？', '提示', { type: 'warning' }).then(() => emit('revoke', props.msg)).catch(() => {})
}

const handlePay = () => emit('pay', props.msg)

onMounted(() => startTimer())
onUnmounted(() => { if (timer) clearInterval(timer) })
</script>

<style scoped>
/* 样式大体复用特价卡，色调改为蓝色系 */
.freight-card-wrapper { width: 260px; background: #fff; border-radius: 8px; border: 1px solid #d9ecff; overflow: hidden; box-shadow: 0 4px 12px rgba(64, 158, 255, 0.1); transition: all 0.3s; }
.freight-card-wrapper.is-invalid { border-color: #ebeef5; filter: grayscale(100%); opacity: 0.8; box-shadow: none; }
.card-header { background: linear-gradient(135deg, #ecf5ff, #d9ecff); padding: 8px 12px; color: #409eff; display: flex; align-items: center; font-size: 13px; }
.status-tag { margin-left: auto; background: rgba(64, 158, 255, 0.1); padding: 2px 6px; border-radius: 4px; font-size: 12px; }
.card-body { padding: 15px 12px; display: flex; align-items: center; justify-content: space-between; }
.order-info { flex: 1; overflow: hidden; }
.title { font-size: 13px; color: #303133; font-weight: bold; margin-bottom: 4px; }
.sn-text { font-size: 12px; color: #909399; font-family: monospace; }
.fee-box { text-align: right; color: #f56c6c; margin-left: 10px; }
.currency { font-size: 12px; }
.amount { font-size: 20px; font-weight: bold; }
.fee-label { font-size: 12px; color: #909399; margin-top: 2px; }
.countdown-section { padding: 0 12px 10px; }
.time-text { font-size: 12px; color: #909399; margin-bottom: 4px; text-align: center; font-family: monospace; }
.card-footer { padding: 10px 12px; border-top: 1px solid #ebeef5; background: #fafafa; }
</style>
