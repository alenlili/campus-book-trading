<template>
  <div class="exclusive-card-wrapper" :class="{ 'is-invalid': effectiveStatus !== 0 }"> <div class="card-header">
    <el-icon><Discount /></el-icon>
    <span style="margin-left: 5px; font-weight: bold;">专属特价卡</span>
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
          {{ effectiveStatus === 0 ? '立即支付' : (effectiveStatus === 3 ? '已过期' : '已失效') }}
        </el-button>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { Discount } from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'

const props = defineProps({
  msg: { type: Object, required: true },
  myUserId: { type: Number, required: true }
})

const emit = defineEmits(['revoke', 'pay'])

// 解析 JSON，加入防御容错
const cardData = computed(() => {
  try {
    return typeof props.msg.extData === 'string' ? JSON.parse(props.msg.extData) : props.msg.extData
  } catch (e) {
    return { status: 3 } // 解析失败当失效处理
  }
})

const isMe = computed(() => props.msg.fromUserId === props.myUserId)

const timeLeft = ref(0)
let timer = null

const localExpired = ref(Date.now() > cardData.value.expireTime)

// 核销与撤销状态以服务端记录为准，本地计时仅用于显示过期。
const effectiveStatus = computed(() => {
  if (cardData.value.status === 0 && localExpired.value) return 3
  return cardData.value.status
})

// 状态机文案
const statusText = computed(() => {
  switch (effectiveStatus.value) {
    case 0: return '待支付'
    case 1: return '已交易'
    case 2: return '已撤销'
    case 3: return '已过期'
    default: return '未知状态'
  }
})

// 计算倒计时百分比
const timePercentage = computed(() => {
  if (effectiveStatus.value !== 0) return 0
  const total = cardData.value.expireTime - cardData.value.createTime
  if (total <= 0) return 0
  return Math.max(0, Math.min(100, (timeLeft.value / total) * 100))
})

// 进度条颜色渐变警示
const progressColor = computed(() => {
  if (timePercentage.value < 20) return '#f56c6c' // 红色警告
  if (timePercentage.value < 50) return '#e6a23c' // 橙色
  return '#67c23a' // 绿色
})

// 格式化倒计时时分秒
const formattedTimeLeft = computed(() => {
  if (timeLeft.value <= 0) return '00:00:00'
  const h = Math.floor(timeLeft.value / 3600000).toString().padStart(2, '0')
  const m = Math.floor((timeLeft.value % 3600000) / 60000).toString().padStart(2, '0')
  const s = Math.floor((timeLeft.value % 60000) / 1000).toString().padStart(2, '0')
  return `${h}:${m}:${s}`
})

// 有效期过去三分之一后，发送者可在卡片上撤销报价。
const canRevoke = computed(() => {
  const totalDuration = cardData.value.expireTime - cardData.value.createTime
  const passedTime = Date.now() - cardData.value.createTime
  return passedTime >= (totalDuration / 3)
})

const startTimer = () => {
  if (effectiveStatus.value !== 0) return

  const updateTimer = () => {
    const now = Date.now()
    timeLeft.value = Math.max(0, cardData.value.expireTime - now)

    if (timeLeft.value <= 0) {
      clearInterval(timer)
      localExpired.value = true // 时间一到，触发 UI 重绘，瞬间变为“已过期”
    }
  }

  updateTimer() // 先执行一次防闪烁
  timer = setInterval(updateTimer, 1000)
}

const handleRevoke = () => {
  ElMessageBox.confirm('撤销后买家将无法通过此卡片交易，确定撤销？', '提示', { type: 'warning' })
      .then(() => emit('revoke', props.msg))
      .catch(() => {})
}

const handlePay = () => {
  emit('pay', props.msg)
}

onMounted(() => {
  startTimer()
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.exclusive-card-wrapper {
  width: 260px;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #f2cfaf;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(230, 162, 60, 0.15);
  transition: all 0.3s;
}
.exclusive-card-wrapper.is-invalid {
  border-color: #ebeef5;
  filter: grayscale(100%);
  opacity: 0.8;
  box-shadow: none;
}
.card-header {
  background: linear-gradient(135deg, #fdf6ec, #faecd8);
  padding: 8px 12px;
  color: #e6a23c;
  display: flex;
  align-items: center;
  font-size: 13px;
}
.status-tag {
  margin-left: auto;
  background: rgba(230, 162, 60, 0.1);
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 12px;
}
.card-body {
  padding: 12px;
  display: flex;
  gap: 10px;
}
.book-cover {
  width: 50px;
  height: 65px;
  border-radius: 4px;
  flex-shrink: 0;
}
.book-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  overflow: hidden;
}
.title {
  font-size: 13px;
  color: #303133;
  line-height: 1.4;
}
.custom-price {
  font-size: 16px;
  color: #f56c6c;
  font-weight: bold;
}
.original-price {
  font-size: 12px;
  color: #c0c4cc;
  text-decoration: line-through;
  margin-left: 6px;
}
.countdown-section {
  padding: 0 12px 10px;
}
.time-text {
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
  text-align: center;
  font-family: monospace;
}
.card-footer {
  padding: 10px 12px;
  border-top: 1px solid #ebeef5;
  background: #fafafa;
}
</style>
