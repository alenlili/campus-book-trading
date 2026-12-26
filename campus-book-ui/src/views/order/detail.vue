<template>
  <div class="desktop-order-container">
    <div class="minimal-back-btn" @click="handleSmartBack">
      <el-icon size="24"><ArrowLeft /></el-icon>
    </div>
    <div class="order-header-board">
      <div class="status-banner" :class="bannerColorClass">
        <h1 class="main-status">{{ humanizedStatusTitle }}</h1>
        <p class="sub-status-desc">{{ humanizedStatusDesc }}</p>
      </div>
    </div>

    <div v-if="loading" v-loading="loading" style="height: 400px;"></div>

    <template v-else-if="orderInfo">

      <div class="unpaid-banner" v-if="timeLeft > 0">
        <div class="banner-content">
          <el-icon :size="28" color="#f56c6c"><WarningFilled /></el-icon>
          <div style="margin-left: 12px;">
            <h2 style="margin: 0; color: #f56c6c; font-size: 18px;">等待付款</h2>
            <p style="margin: 6px 0 0 0; font-size: 13px; color: #606266;">
              剩余 <span style="color: #f56c6c; font-weight: bold; font-size: 16px;">{{ formattedTimeLeft }}</span>
            </p>
          </div>
        </div>
        <div class="banner-actions">
          <div style="font-size: 18px; font-weight: bold; color: #f56c6c; margin-right: 20px;">
            应付: ￥{{ orderInfo.totalAmount.toFixed(2) }}
          </div>
        </div>
      </div>

      <el-card shadow="never" class="timeline-card" v-if="orderInfo.orderStatus !== 3">
        <el-steps :active="currentStepIndex" align-center finish-status="success">
          <el-step v-for="step in orderSteps" :key="step.title" :title="step.title" :description="step.time || ''" />
        </el-steps>
      </el-card>

      <el-row :gutter="20" class="main-content-row">

        <el-col :xs="24" :sm="24" :md="16">

          <div class="trade-parties-board" style="margin-bottom: 20px;">
            <div class="party-card" :class="{ 'is-me': isBuyer }">
              <el-avatar :size="45" :src="orderInfo.buyerAvatar ? (orderInfo.buyerAvatar) : '/avatar.svg'" />
              <div class="party-info">
                <span class="role-tag">买家 {{ isBuyer ? '(我)' : '' }}</span>
                <span class="nickname">{{ orderInfo.buyerNickname || '未知用户' }}</span>
              </div>
            </div>

            <div class="trade-arrow">
              <el-icon size="20"><Switch /></el-icon>
            </div>

            <div class="party-card" :class="{ 'is-me': isSeller }">
              <el-avatar :size="45" :src="orderInfo.sellerAvatar ? (orderInfo.sellerAvatar) : '/avatar.svg'" />
              <div class="party-info">
                <span class="role-tag">卖家 {{ isSeller ? '(我)' : '' }}</span>
                <span class="nickname">{{ orderInfo.sellerNickname || '未知用户' }}</span>
              </div>
            </div>
          </div>

          <el-card shadow="never" class="snapshot-card">
            <template #header><span class="card-title">商品明细</span></template>

            <div class="book-snapshot" @click="goToBookDetail">
              <el-image :src="orderInfo.coverImage || '/book.svg'" class="book-cover" fit="cover" />
              <div class="book-info">
                <h3>《{{ orderInfo.bookTitle || '未知书籍' }}》</h3>
                <div class="tags-row">
                  <el-tag size="small" type="info">{{ orderInfo.deliveryMethod === 2 ? '电子资料' : (orderInfo.deliveryMethod === 1 ? '面交商品' : '快递商品') }}</el-tag>
                  <el-tag size="small" type="danger" effect="plain" v-if="isOfficialSeller">官方优选</el-tag>
                </div>
              </div>
              <div class="price-snapshot">
                <div class="current-price">￥{{ goodsAmount.toFixed(2) }}</div>
                <div class="original-price" v-if="orderInfo.originalAmount > goodsAmount">原价: ￥{{ orderInfo.originalAmount }}</div>
                <div class="qty">× {{ orderInfo.stockQuantity || 1 }}</div>
              </div>
            </div>

            <el-divider border-style="dashed" />

            <div class="finance-summary" style="margin-top: 15px; padding: 15px; background: #fafafa; border-radius: 6px;">
              <div class="row" style="display: flex; justify-content: space-between; margin-bottom: 10px; color: #606266;">
                <span class="label">商品总计</span>
                <span class="val">￥{{ goodsAmount.toFixed(2) }}</span>
              </div>

              <div v-if="orderInfo.deliveryMethod === 0" class="row" style="display: flex; justify-content: space-between; margin-bottom: 10px; color: #606266;">
                <span class="label">配送运费</span>
                <span class="val" v-if="orderInfo.freightStatus === 0">￥{{ (orderInfo.freightFee || 0).toFixed(2) }}</span>
                <span class="val" v-else style="color: #f56c6c; font-weight: bold; font-size: 13px;">待补交 (待协商)</span>
              </div>

              <el-divider border-style="dashed" style="margin: 12px 0;" />

              <div class="row total" style="display: flex; justify-content: space-between; align-items: center;">
                <span class="label" style="font-weight: bold; color: #303133; font-size: 15px;">{{ orderInfo.payStatus === 1 ? '实付款' : '订单金额' }}</span>
                <span class="val highlight-red" style="color: #f56c6c; font-size: 20px; font-weight: bold;">￥{{ (orderInfo.totalAmount || 0).toFixed(2) }}</span>
              </div>
            </div>
          </el-card>

          <el-card shadow="never" class="meta-card" style="margin-top: 20px;">
            <div class="meta-item">
              <span>订单编号：</span>
              <span class="selectable">{{ orderInfo.orderSn }}</span>
            </div>
            <div class="meta-item">
              <span>创建时间：</span>
              <span>{{ orderInfo.createTime }}</span>
            </div>
            <div class="meta-item" v-if="orderInfo.payTime">
              <span>付款时间：</span>
              <span>{{ orderInfo.payTime }}</span>
            </div>
            <div class="meta-item" v-if="orderInfo.sendTime">
              <span>{{ orderInfo.deliveryMethod === 1 ? '面交打卡' : '发货时间' }}：</span>
              <span>{{ orderInfo.sendTime }}</span>
            </div>
            <div class="meta-item" v-if="orderInfo.finishTime">
              <span>完成时间：</span>
              <span>{{ orderInfo.finishTime }}</span>
            </div>

            <template v-if="orderInfo.orderStatus === 3">
              <div class="meta-item">
                <span>取消时间：</span>
                <span style="color: #909399;">{{ orderInfo.cancelTime }}</span>
              </div>
              <div class="meta-item" style="display: flex; align-items: flex-start;">
                <span>取消原因：</span>
                <span style="color: #606266; line-height: 1.5; flex: 1;">
                  <el-tag
                      size="small"
                      :type="orderInfo.cancelType === 2 ? 'danger' : 'info'"
                      style="margin-right: 5px; vertical-align: middle;"
                  >
                    {{ orderInfo.cancelType === 2 ? '平台干预' : (orderInfo.cancelType === 0 ? '买家取消' : '卖家取消') }}
                  </el-tag>
                  <span style="vertical-align: middle;">{{ orderInfo.cancelReason || '无详细原因' }}</span>
                </span>
              </div>
            </template>
          </el-card>
        </el-col>

        <el-col :xs="24" :sm="24" :md="8">

          <el-card shadow="never" class="action-console-card">
            <template #header><span class="card-title">订单操作</span></template>

            <div class="delivery-board">
              <template v-if="orderInfo.deliveryMethod === 0">
                <div class="board-title">📍 收货地址</div>
                <div class="board-content">{{ orderInfo.address || '暂无地址信息' }}</div>

                <div v-if="orderInfo.trackingNumber" style="margin-top: 15px;">
                  <div class="board-title">📦 物流单号</div>
                  <div class="board-content selectable highlight-box" style="color: #409EFF; font-weight: bold;">
                    {{ orderInfo.trackingNumber }}
                  </div>
                </div>
              </template>

              <div v-else class="board-title">
                {{ orderInfo.deliveryMethod === 1 ? '🤝 当面交接' : '📥 电子交付' }}
              </div>
            </div>

            <div class="remark-board" v-if="orderInfo.remark">
              <div class="board-title">📝 买家留言</div>
              <div class="board-content quote-style">"{{ orderInfo.remark }}"</div>
            </div>

            <el-divider />

            <div class="action-buttons-group">

              <el-button class="full-width-btn" @click="handleChat" plain>
                <el-icon><ChatDotRound /></el-icon> {{ isBuyer ? '联系卖家' : '联系买家' }}
              </el-button>

              <template v-if="orderInfo.payStatus === 0 && orderInfo.orderStatus !== 3">
                <el-button type="danger" class="full-width-btn shadow-btn" v-if="isBuyer && timeLeft > 0" @click="handlePayNow">💳 立即付款</el-button>
                <el-button plain class="full-width-btn" v-if="isBuyer" @click="handleCancel">取消订单</el-button>
              </template>

              <template v-if="orderInfo.payStatus === 1 && orderInfo.orderStatus === 0">
                <el-button type="primary" class="full-width-btn shadow-btn" v-if="isSeller && orderInfo.deliveryMethod === 0" @click="handleDeliver">
                  📦 我已寄出，录入单号
                </el-button>
                <el-button type="success" class="full-width-btn shadow-btn" v-if="isBuyer && orderInfo.deliveryMethod === 1" @click="handleReceive">
                  🤝 确认收货
                </el-button>
              </template>

              <template v-if="orderInfo.orderStatus === 1">
                <el-button type="success" class="full-width-btn shadow-btn" v-if="isBuyer" @click="handleReceive">
                  📦 确认收到货物
                </el-button>
                <div class="wait-tip" v-if="isSeller">等待买家查收并确认...</div>
              </template>

              <template v-if="orderInfo.orderStatus === 2">
                <el-button type="primary" class="full-width-btn shadow-btn" v-if="isBuyer && orderInfo.deliveryMethod === 2" @click="router.push('/library')">
                  📥 打开电子书库
                </el-button>

                <template v-if="!isRated">
                  <el-button
                      type="warning"
                      plain
                      class="full-width-btn"
                      v-if="canRate"
                      :disabled="currentUserStatus === 1"
                      @click="handleRate"
                  >
                    {{ currentUserStatus === 1 ? '🚫 账号异常，无法评价' : '⭐ 评价本次交易' }}
                  </el-button>
                </template>
                <div class="wait-tip" v-else>感谢您的评价！</div>
              </template>

              <template v-if="orderInfo.orderStatus === 3">
                <div class="wait-tip text-danger">订单已终止，交易关闭</div>
              </template>

              <el-button
                  v-if="canAppeal"
                  class="full-width-btn"
                  type="danger"
                  plain
                  @click="openAppealDialog"
              >
                🚨 交易申诉
              </el-button>
              <template v-if="orderInfo.hasPendingAppeal">
                <div class="wait-tip" style="background: #fdf6ec; color: #e6a23c; border: 1px dashed #faecd8;">
                  ⚖️ 申诉处理中，请耐心等待
                </div>
              </template>

            </div>
          </el-card>

        </el-col>
      </el-row>
    </template>
  </div>

  <el-dialog v-model="deliveryDialogVisible" title="📦 录入发货信息" width="400px" center destroy-on-close>
    <el-form :model="deliveryForm" label-width="80px" label-position="left">
      <el-form-item label="快递公司" required>
        <el-select
            v-model="deliveryForm.company"
            filterable
            allow-create
            default-first-option
            placeholder="请选择或输入快递公司"
            style="width: 100%;"
        >
          <el-option label="顺丰速运" value="顺丰速运" />
          <el-option label="京东物流" value="京东物流" />
          <el-option label="中通快递" value="中通快递" />
          <el-option label="圆通速递" value="圆通速递" />
          <el-option label="申通快递" value="申通快递" />
          <el-option label="韵达速递" value="韵达速递" />
          <el-option label="极兔速递" value="极兔速递" />
          <el-option label="菜鸟速递" value="菜鸟速递" />
          <el-option label="德邦快递" value="德邦快递" />
          <el-option label="邮政EMS (特快专递)" value="邮政EMS" />
          <el-option label="中国邮政 (平邮/国内小包)" value="中国邮政" />
        </el-select>
      </el-form-item>
      <el-form-item label="运单号码" required>
        <el-input v-model="deliveryForm.trackNum" placeholder="请输入快递单号" clearable />
      </el-form-item>
    </el-form>
    <div style="font-size: 12px; color: #909399; margin-top: 10px; text-align: center;">
      提示：如果没有对应的快递公司，可直接在框内输入。
    </div>
    <template #footer>
      <el-button @click="deliveryDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="submitDelivery" style="width: 120px;">确认发货</el-button>
    </template>
  </el-dialog>

  <ReviewModal ref="reviewRef" @success="onReviewSuccess" />

  <FeedbackDialog
      v-model="appealVisible"
      :type="2"
      :targetId="orderInfo?.id"
      @success="handleAppealSuccess"
  />

  <CashierModal ref="cashierRef" @success="onPaySuccess" @timeout="onPayTimeout" />

</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotRound, ArrowLeft, Switch, WarningFilled } from '@element-plus/icons-vue'
import { getOrderDetail, deliverOrder, receiveOrder, cancelOrder } from '@/api/order'
import ReviewModal from '@/components/Review/ReviewModal.vue'
import FeedbackDialog from '@/components/FeedbackDialog.vue'
import CashierModal from '@/components/CashierModal.vue'
import { sessionInfo } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const orderInfo = ref(null)
const currentUserStatus = ref(sessionInfo().status || 0)
const reviewRef = ref(null)
const cashierRef = ref(null)

const isRated = computed(() => orderInfo.value?.hasReviewed || false)

const currentUserId = sessionInfo().userId
const isBuyer = computed(() => orderInfo.value?.buyerId === currentUserId)
const isSeller = computed(() => orderInfo.value?.sellerId === currentUserId)

const isOfficialSeller = computed(() => orderInfo.value?.sellerType === 'official')

// 官方卖家不参与对买家的评价。
const canRate = computed(() => {
  if (isBuyer.value) return true;
  if (isSeller.value && !isOfficialSeller.value) return true;
  return false;
})

// 先判断交易关闭，再按付款和履约状态显示进度。
const humanizedStatusTitle = computed(() => {
  if (!orderInfo.value) return ''
  const s = orderInfo.value.orderStatus
  const d = orderInfo.value.deliveryMethod
  const p = orderInfo.value.payStatus

  if (s === 3) return '交易关闭'
  if (p === 0) return timeLeft.value > 0 ? '等待买家付款' : '付款时间已结束'
  if (s === 0) {
    if (d === 0) return '等待卖家发货'
    if (d === 1) return '协商面交中'
  }
  if (s === 1) return '卖家已发货'
  if (s === 2) return '交易成功'
  return '处理中'
})

const humanizedStatusDesc = computed(() => {
  if (!orderInfo.value) return ''
  const s = orderInfo.value.orderStatus
  const d = orderInfo.value.deliveryMethod
  const p = orderInfo.value.payStatus

  if (s === 3) return orderInfo.value.cancelReason || '订单已取消'
  if (p === 0) return timeLeft.value > 0 ? '请在倒计时结束前付款' : '正在核对订单状态'
  if (s === 0 && d === 0) return isBuyer.value ? '已提醒卖家尽快为您打包寄出' : '买家已付款，请尽快安排发货'
  if (s === 0 && d === 1) return '请与对方约好面交时间和地点'
  if (s === 1) return isBuyer.value ? '请留意物流信息' : '请关注物流状态，等待买家签收'
  if (s === 2) return !isRated.value && canRate.value ? '可以评价本次交易了' : '交易已完成'
  return ''
})

const bannerColorClass = computed(() => {
  const s = orderInfo.value?.orderStatus
  const p = orderInfo.value?.payStatus
  if (s === 2) return 'bg-success'
  if (s === 3) return 'bg-info'
  if (p === 0) return 'bg-warning'
  return 'bg-primary'
})

const timeLeft = ref(0)
let timer
let refreshTimer
let closed = false
const formattedTimeLeft = computed(() => {
  const seconds = Math.ceil(timeLeft.value / 1000)
  return `${Math.floor(seconds / 60)}分${String(seconds % 60).padStart(2, '0')}秒`
})

const startPaymentTimer = () => {
  clearInterval(timer)
  clearTimeout(refreshTimer)
  timeLeft.value = orderInfo.value.remainingMs || 0
  if (!timeLeft.value || closed) return

  // 合并付款以整张支付单的截止时间为准，本地只计算自收到响应以来经过的时长。
  const end = Date.now() + timeLeft.value
  timer = setInterval(() => {
    timeLeft.value = Math.max(0, end - Date.now())
    if (timeLeft.value === 0) {
      clearInterval(timer)
      // 超时任务每分钟运行一次。留出处理时间，只回查一次，避免等待关单时循环刷新。
      refreshTimer = setTimeout(fetchDetail, 62000)
    }
  }, 1000)
}

const goodsAmount = computed(() => Number(orderInfo.value.totalAmount) - Number(orderInfo.value.freightFee || 0))
const orderSteps = computed(() => {
  const order = orderInfo.value
  const steps = [
    { title: '提交订单', time: order.createTime, done: true },
    { title: '买家付款', time: order.payTime, done: order.payStatus === 1 }
  ]
  if (order.deliveryMethod === 0) {
    steps.push({ title: '卖家发货', time: order.sendTime, done: order.orderStatus >= 1 })
  }
  steps.push({
    title: ['确认收货', '当面验收', '电子交付'][order.deliveryMethod],
    time: order.finishTime, done: order.orderStatus === 2
  })
  if (canRate.value) steps.push({ title: '商品评价', done: isRated.value })
  return steps
})
const currentStepIndex = computed(() => {
  const index = orderSteps.value.findIndex(step => !step.done)
  return index === -1 ? orderSteps.value.length : index
})

const fetchDetail = async () => {
  const id = route.params.id
  if (!id) return
  try {
    const res = await getOrderDetail(id)
    if (closed) return
    orderInfo.value = res.data

    startPaymentTimer()

  } catch (e) {
    ElMessage.error('订单不存在或无权查看')
    router.replace('/order')
  } finally {
    loading.value = false
  }
}
onMounted(() => fetchDetail())

onUnmounted(() => {
  closed = true
  clearInterval(timer)
  clearTimeout(refreshTimer)
})

const handlePayNow = () => {
  cashierRef.value.open({
    orderIds: [orderInfo.value.id],
    amount: orderInfo.value.totalAmount,
    createTime: orderInfo.value.createTime // 沿用下单时间，重新打开收银台不会重置倒计时
  })
}

const onPaySuccess = () => {
  fetchDetail()
}

const onPayTimeout = () => {
  fetchDetail()
}

const deliveryDialogVisible = ref(false)
const deliveryForm = ref({ company: '顺丰速运', trackNum: '' })

const handleDeliver = () => {
  deliveryForm.value.trackNum = ''
  deliveryDialogVisible.value = true
}

const submitDelivery = async () => {
  if (!deliveryForm.value.company || !deliveryForm.value.trackNum.trim()) {
    ElMessage.warning('请完整填写快递公司与单号')
    return
  }
  try {
    const finalTrackingString = `${deliveryForm.value.company}(${deliveryForm.value.trackNum.trim()})`
    await deliverOrder(orderInfo.value.id, finalTrackingString)

    ElMessage.success('发货成功！包裹已启程。')
    deliveryDialogVisible.value = false
    fetchDetail()
  } catch (e) {
    ElMessage.error('发货失败，请重试')
  }
}

const handleReceive = () => {
  ElMessageBox.confirm('确定已收到商品吗？', '确认收货', { confirmButtonText: '确认收货', type: 'warning' }).then(async () => {
    await receiveOrder(orderInfo.value.id)
    ElMessage.success('交易完成！')
    fetchDetail()
  }).catch(() => {})
}

const handleCancel = () => {
  ElMessageBox.prompt('请输入取消原因', '取消订单', {
    confirmButtonText: '确认',
    type: 'error',
    inputPattern: /.+/,
    inputErrorMessage: '原因不能为空'
  }).then(async ({ value }) => {
    await cancelOrder(orderInfo.value.id, value)
    ElMessage.success('订单已关闭')
    await fetchDetail()
  }).catch(() => {})
}

const goToBookDetail = () => {
  if (orderInfo.value?.bookId) {
    window.open(router.resolve(`/book/${orderInfo.value.bookId}`).href, '_blank')
  }
}

const handleChat = () => {
  const targetId = isBuyer.value ? orderInfo.value.sellerId : orderInfo.value.buyerId
  router.push({ path: '/message', query: { contactId: targetId } })
}

const handleRate = () => {
  const myRole = isBuyer.value ? 1 : 2
  reviewRef.value.open({
    orderId: orderInfo.value.id,
    evaluateRole: myRole,
    sellerType: orderInfo.value.sellerType || 'c2c',
    singleSidedReview: orderInfo.value.singleSidedReview
  })
}

const onReviewSuccess = () => {
  fetchDetail()
}

const handleSmartBack = () => {
  if (window.history.state && window.history.state.back) {
    router.back()
  } else {
    if (window.opener) {
      window.close()
    } else {
      router.push('/order')
    }
  }
}

const appealVisible = ref(false)

const canAppeal = computed(() => {
  if (!orderInfo.value || orderInfo.value.payStatus !== 1 || orderInfo.value.orderStatus === 3) return false
  if (orderInfo.value.hasPendingAppeal) return false
  const status = orderInfo.value.orderStatus

  if (isBuyer.value) {
    return status === 2
  }
  if (isSeller.value) {
    return status === 0 || status === 1
  }
  return false
})

const openAppealDialog = () => {
  appealVisible.value = true
}

const handleAppealSuccess = () => {
  ElMessage({
    message: '申诉已提交',
    type: 'success',
    duration: 3000
  })
  fetchDetail()
}
</script>

<style scoped>
.desktop-order-container { max-width: 1100px; margin: 20px auto; padding-bottom: 80px; }

.order-header-board { margin-bottom: 25px; border-radius: 12px; overflow: hidden; }
.status-banner { padding: 40px 50px; color: #fff; }
.bg-primary { background: linear-gradient(135deg, #409EFF, #79bbff); }
.bg-success { background: linear-gradient(135deg, #67C23A, #95d475); }
.bg-info { background: linear-gradient(135deg, #909399, #c8c9cc); }
.bg-warning { background: linear-gradient(135deg, #E6A23C, #f3d19e); }
.main-status { margin: 0 0 10px 0; font-size: 28px; font-weight: 600; }
.sub-status-desc { margin: 0; font-size: 15px; opacity: 0.9; }

.timeline-card { margin-bottom: 20px; padding: 20px 0; border-radius: 8px; }


.snapshot-card, .action-console-card { border-radius: 8px; }
.meta-card { border-radius: 8px; margin-top: 20px; }
.main-content-row { display: flex; align-items: flex-start; }
.card-title { font-weight: 600; font-size: 16px; color: #303133; }

.book-snapshot { display: flex; gap: 20px; cursor: pointer; padding: 15px; background: #f8f9fa; border-radius: 8px; transition: 0.3s; }
.book-snapshot:hover { background: #f0f2f5; }
.book-cover { width: 90px; height: 120px; border-radius: 6px; border: 1px solid #ebeef5; }
.book-info { flex: 1; min-width: 0; overflow-wrap: anywhere; }
.book-info h3 { margin: 0 0 15px 0; font-size: 16px; color: #303133; }
.tags-row { display: flex; gap: 8px; flex-wrap: wrap; }
.price-snapshot { text-align: right; }
.current-price { font-size: 20px; color: #303133; font-weight: bold; }
.original-price { font-size: 13px; color: #909399; text-decoration: line-through; margin: 5px 0; }
.qty { font-size: 14px; color: #606266; }

.finance-summary { padding: 0 15px; }
.finance-summary .row { display: flex; justify-content: flex-end; align-items: center; margin-bottom: 12px; font-size: 14px; color: #606266; }
.finance-summary .label { width: 100px; text-align: right; }
.finance-summary .val { width: 120px; text-align: right; }
.highlight-orange { color: #ff9900; }
.highlight-red { color: #f56c6c; font-size: 22px; font-weight: bold; }

.meta-card .meta-item { margin-bottom: 10px; font-size: 13px; color: #606266; }
.meta-item .selectable { user-select: text; color: #303133; }

.delivery-board .board-title, .remark-board .board-title { font-weight: bold; color: #303133; margin-bottom: 8px; font-size: 14px; }
.board-content { font-size: 14px; color: #606266; line-height: 1.6; }
.highlight-box { background: #fdf6ec; color: #e6a23c; padding: 10px; border-radius: 6px; font-size: 13px; }
.quote-style { font-style: italic; color: #909399; }
.remark-board { margin-top: 20px; }

.action-buttons-group { display: flex; flex-direction: column; gap: 15px; }
.full-width-btn { width: 100%; margin-left: 0 !important; }
.shadow-btn { box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2); }
.wait-tip { text-align: center; color: #909399; font-size: 14px; padding: 10px 0; background: #f5f7fa; border-radius: 4px; }
.text-danger { color: #f56c6c; }

.minimal-back-btn {
  display: inline-flex; align-items: center; justify-content: center;
  width: 40px; height: 40px; border-radius: 50%; cursor: pointer;
  margin-bottom: 15px; transition: background 0.3s; color: #606266;
}
.minimal-back-btn:hover { background: #f0f2f5; color: #303133; }

.trade-parties-board {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f8f9fa;
  border-radius: 8px;
  padding: 15px 20px;
  border: 1px solid #ebeef5;
}
.party-card {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  padding: 10px;
  border-radius: 6px;
  transition: background 0.3s;
}
.party-card.is-me {
  background: rgba(64, 158, 255, 0.05);
}
.party-card.is-me .nickname {
  color: #409EFF;
  font-weight: bold;
}
.party-info {
  display: flex;
  flex-direction: column;
}
.role-tag {
  font-size: 12px;
  color: #909399;
  margin-bottom: 2px;
}
.nickname {
  font-size: 14px;
  color: #303133;
}
.trade-arrow {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #c0c4cc;
  padding: 0 15px;
}
.unpaid-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background-color: #fef0f0;
  border: 1px solid #fde2e2;
  border-radius: 8px;
  padding: 18px 25px;
  margin-bottom: 20px;
  transition: all 0.3s ease;
}

.unpaid-banner:hover {
  background-color: #fff;
  border-color: #fbc4c4;
  box-shadow: 0 2px 12px 0 rgba(245, 108, 108, 0.1);
}

.unpaid-banner .banner-content {
  display: flex;
  align-items: center;
}
.unpaid-banner .banner-actions {
  display: flex;
  align-items: center;
}
.meta-item, .board-content, .nickname { overflow-wrap: anywhere; }
@media (max-width: 991px) {
  .main-content-row { row-gap: 16px; }
  .main-content-row > :last-child { order: -1; }
  .action-buttons-group { display: grid; grid-template-columns: repeat(auto-fit, minmax(125px, 1fr)); gap: 10px; }
}
@media (max-width: 640px) {
  .desktop-order-container { margin: 0 auto; padding-bottom: 0; }
  .desktop-order-container :deep(.el-card__body),
  .desktop-order-container :deep(.el-card__header) { padding: 14px; }
  .status-banner { padding: 20px 22px; }
  .main-status { font-size: 22px; }
  .sub-status-desc { font-size: 14px; }
  .timeline-card { padding: 2px 0; margin-bottom: 14px; }
  .timeline-card :deep(.el-step__title) { font-size: 12px; }
  .timeline-card :deep(.el-step__description) { display: none; }
  .unpaid-banner { flex-wrap: wrap; gap: 10px; padding: 16px; }
  .trade-parties-board { padding: 6px; }
  .trade-arrow { padding: 0 5px; }
  .party-card { min-width: 0; gap: 6px; padding: 6px; }
  .party-card :deep(.el-avatar) { --el-avatar-size: 32px !important; flex-shrink: 0; }
  .party-info { min-width: 0; }
  .nickname { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .book-snapshot { display: grid; grid-template-columns: 65px minmax(0, 1fr); gap: 10px; padding: 10px; }
  .book-cover { width: 63px; height: 86px; grid-row: span 2; }
  .book-info h3 { margin-bottom: 6px; font-size: 15px; }
  .price-snapshot { display: flex; gap: 8px; align-items: baseline; flex-wrap: wrap; text-align: left; }
  .current-price { font-size: 16px; }
  .finance-summary .label { text-align: left; }
  .finance-summary .row { flex-wrap: wrap; gap: 6px; }
  .finance-summary .val { width: auto; }
}
</style>
