<template>

  <div class="page-top-bar">
    <el-button link @click="handleSmartBack" class="back-btn">
      <el-icon size="18"><ArrowLeft /></el-icon> <span style="font-size: 15px; margin-left: 5px;">返回</span>
    </el-button>
  </div>

  <div class="chat-hall-container">
    <div class="chat-sidebar">
      <div class="sidebar-header">近期消息</div>
      <div class="contact-list">
        <div
            v-for="user in visibleContacts" :key="user.contactId"
            class="contact-item"
            :class="{ active: currentContact?.contactId === user.contactId }"
            @click="selectContact(user)"
        >
          <el-badge :value="user.unreadCount" :hidden="!user.unreadCount || user.unreadCount === 0" class="avatar-badge">
            <el-avatar :size="45" :src="user.contactAvatar ? (user.contactAvatar) : '/avatar.svg'" />
          </el-badge>
          <div class="contact-info">
            <div class="info-top">
              <span class="name">{{ user.contactId === 0 ? '系统小助手' : (user.contactName || '平台用户') }}</span>
              <span class="time">{{ formatTime(user.lastTime) }}</span>
            </div>
            <div class="info-bottom text-ellipsis">
              {{ user.msgType === 1 ? '[系统通知]' : user.latestMessage }}
            </div>
          </div>
        </div>
        <el-empty v-if="contacts.length === 0" description="暂无聊天记录" :image-size="80" />
        <div class="load-more-row" v-if="hiddenContactCount > 0">
          <el-button link type="primary" @click="showMoreContacts">查看更多会话 ({{ hiddenContactCount }})</el-button>
        </div>
      </div>
    </div>

    <div class="chat-main" v-if="currentContact">
      <div class="chat-header">
        <span class="chat-title">{{ currentContact.contactName }}</span>
      </div>

      <div class="chat-message-stream" ref="messageStreamRef">
        <div class="load-more-row" v-if="hiddenMessageCount > 0">
          <el-button link type="primary" @click="revealOlderMessages">加载更早消息 ({{ hiddenMessageCount }})</el-button>
        </div>

        <div v-for="msg in visibleMessages" :key="msg.id" class="message-wrapper" :class="{ 'is-me': msg.fromUserId === myUserId, 'is-system': msg.msgType === 1 }">

          <div v-if="msg.msgType === 1" class="system-message-card">
            <el-icon><InfoFilled /></el-icon>
            <span>{{ msg.content }}</span>
          </div>

          <template v-else>
            <el-avatar
                class="msg-avatar"
                :size="36"
                :src="getAvatar(msg.fromUserId)"
                @click="openUserHome(msg.fromUserId)"
                style="cursor: pointer;"
            />
            <div class="msg-bubble">
              <div class="msg-content remark-style" v-if="isOrderRemark(msg.content)">
                <div class="remark-header"><el-icon><ShoppingCart /></el-icon> 拍下提醒</div>
                <div class="remark-book">《{{ parseOrderRemark(msg.content).bookName }}》</div>
                <div class="remark-text">"{{ parseOrderRemark(msg.content).remarkText }}"</div>
              </div>
              <PrivateAttachment v-else-if="msg.msgType === 4 || msg.msgType === 5" :message="msg" />

              <template v-else-if="msg.msgType === 2">
                <ExclusiveCard
                    :msg="msg"
                    :myUserId="myUserId"
                    @revoke="handleRevokeCard"
                    @pay="handlePayCard"
                />
              </template>

              <template v-else-if="msg.msgType === 3">
                <FreightCard :msg="msg" :myUserId="myUserId" @revoke="handleRevokeCard" @pay="handlePayFreightCard" />
              </template>

              <div class="msg-content" v-else>{{ msg.content }}</div>

              <div class="msg-time">
                <span
                    v-if="msg.fromUserId === myUserId"
                    :style="{ color: msg.isRead === 1 ? '#c0c4cc' : '#409EFF', marginRight: '5px' }"
                >
                  {{ msg.isRead === 1 ? '已读' : '未读' }}
                </span>
                {{ formatTime(msg.createTime) }}
              </div>
            </div>
          </template>

        </div>
      </div>

      <div class="chat-input-area">
        <ChatToolbar
            :current-contact="currentContact"
            :my-user-id="myUserId"
            :my-user-info="myUserInfo"
            :active-orders="activeOrders"
            :is-chat-disabled="isChatDisabled"
            :is-human-service-active="isHumanServiceActive"
            @message-sent="handleToolbarMessageSent"
            @transfer-human="handleTransferHuman"
        />

        <el-input
            v-model="inputText"
            type="textarea"
            :rows="3"
            :disabled="isChatDisabled"
            :placeholder="myStatus === 1 ? '🚫 您的账号已被封禁，无法发送消息' : (targetStatus === 1 ? '🚫 对方账号异常，当前无法发送消息' : ((chatRelationStatus === 3 || chatRelationStatus === 4) ? '🚫 由于一方隐私保护设置，当前无法发送消息' : '按 Enter 发送，Shift + Enter 换行...'))"
            resize="none"
            @keydown.enter.prevent="handleEnter"
        />

        <div class="action-row">
          <span class="tip" v-if="myStatus === 1" style="color: #f56c6c; font-weight: bold;">
            账号异常，无法发送消息
          </span>
          <span class="tip" v-else-if="targetStatus === 1" style="color: #f56c6c; font-weight: bold;">
            对方账号异常，无法发送消息
          </span>
          <span class="tip" v-else-if="chatRelationStatus === 3 || chatRelationStatus === 4" style="color: #f56c6c; font-weight: bold;">
            已开启隐私保护机制
          </span>
          <span class="tip" v-else>防骚扰机制已开启，请友善沟通</span>

          <el-button
              type="primary"
              :disabled="!inputText.trim() || isChatDisabled"
              @click="sendMsg"
              :loading="sending"
          >
            发送 (Enter)
          </el-button>
        </div>
      </div>
    </div>

    <div class="chat-empty-state" v-else>
      <el-icon class="huge-icon"><ChatLineRound /></el-icon>
      <p>选择一个联系人开始聊天吧</p>
    </div>

    <TradeSidebar
        v-if="currentContact && activeOrders.length > 0"
        :orders="activeOrders"
        :my-user-id="myUserId"
    />

  </div>

  <CheckoutModal
      v-model="buyDialogVisible"
      :book-info="checkoutProxyBookInfo"
      :ext-msg-id="checkoutMsgId"
      @success="handleCheckoutSuccess"
  />

  <CashierModal ref="cashierRef" @success="onCashierSuccess" />
</template>

<script setup>
import { useChatThread } from '@/composables/useChatThread'
import PrivateAttachment from '@/components/PrivateAttachment.vue'
import { ref, onMounted, nextTick, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { sendMessage, getConversations, getActiveChatOrders } from '@/api/message'
import { getRelationStatus } from '@/api/relation'
import { getUserInfo } from '@/api/user'
import { getBookDetail } from '@/api/book'
import request from '@/utils/request'
import { InfoFilled, ChatLineRound, ArrowLeft, ShoppingCart } from '@element-plus/icons-vue'
import ExclusiveCard from "@/components/Message/ExclusiveCard.vue"
import FreightCard from '@/components/Message/FreightCard.vue'
import CashierModal from "@/components/CashierModal.vue"
import CheckoutModal from "@/components/mall/CheckoutModal.vue"
import TradeSidebar from "@/components/Message/TradeSidebar.vue"
import ChatToolbar from "@/components/Message/ChatToolbar.vue"
import { useVisibleWindow } from '@/composables/useListWindow'

const router = useRouter()
const route = useRoute()

const myUserInfo = computed(() => JSON.parse(localStorage.getItem('userInfo') || '{}'))
const myUserId = computed(() => myUserInfo.value.userId)
const myId = computed(() => Number(myUserInfo.value.userId))

const contacts = ref([])
const currentContact = ref(null)
const messages = ref([])
const activeOrders = ref([])
const inputText = ref('')
const sending = ref(false)
const messageStreamRef = ref(null)
const {
  visibleList: visibleContacts,
  hiddenCount: hiddenContactCount,
  showMore: showMoreContacts
} = useVisibleWindow(contacts, { initial: 40, step: 40 })
const {
  visibleList: visibleMessages,
  hiddenCount: hiddenMessageCount,
  showMore: showOlderMessages,
  resetWindow: resetMessageWindow
} = useVisibleWindow(messages, { initial: 80, step: 80, fromEnd: true })

const myStatus = ref(0)             // 0 正常，1 封禁
const targetStatus = ref(0)
const chatRelationStatus = ref(0)   // 0 无关系，1 关注，2 互关，3 已拉黑，4 被拉黑

const isChatDisabled = computed(() => {
  if (myStatus.value === 1) return true
  if (targetStatus.value === 1) return true
  if (chatRelationStatus.value === 3 || chatRelationStatus.value === 4) return true
  return false
})

const checkChatRelation = async (targetUserId) => {
  if (!targetUserId || targetUserId === 0) return (chatRelationStatus.value = 0)
  try {
    const res = await getRelationStatus(targetUserId)
    if (currentContact.value?.contactId === targetUserId) chatRelationStatus.value = res.data
  } catch (e) { console.warn("请求未完成") }
}

// 系统助手的联系人 ID 固定为 0。
let contactRequestId = 0
const fetchContacts = async () => {
  const id = ++contactRequestId
  try {
    const res = await getConversations()
    if (id !== contactRequestId) return
    let list = res.data || []
    const helperIndex = list.findIndex(c => c.contactId === 0)

    if (helperIndex === -1) {
      list.unshift({
        contactId: 0, contactName: '系统小助手', contactAvatar: '',
        latestMessage: '您好，有任何问题请随时转人工联系我哦~',
        lastTime: new Date().toISOString(), unreadCount: 0, msgType: 1
      })
    } else {
      const helper = list.splice(helperIndex, 1)[0]
      helper.contactName = '系统小助手'
      list.unshift(helper)
    }
    contacts.value = list
  } catch (e) { console.warn("获取联系人失败") }
}

const { loadContact, displayMessage } = useChatThread({
  myUserId, currentContact, messages, activeOrders, fetchContacts,
  resetMessageWindow, scrollToBottom: () => scrollToBottom()
})

const selectContact = async (user) => {
  const contactId = user.contactId
  const load = loadContact(user)
  chatRelationStatus.value = 0
  targetStatus.value = 0
  if (contactId !== 0) {
    checkChatRelation(contactId)
    getUserInfo(contactId).then(({ data }) => {
      if (currentContact.value?.contactId === contactId) {
        targetStatus.value = Number(data?.status || 0)
        if (data?.nickname) user.contactName = data.nickname
        if (data?.avatar) user.contactAvatar = data.avatar
      }
    }).catch(() => {})
  }
  await load
}

const sendMsg = async () => {
  if (!inputText.value.trim() || !currentContact.value || isChatDisabled.value) return
  sending.value = true
  try {
    const res = await sendMessage({
      toUserId: currentContact.value.contactId,
      content: inputText.value,
      msgType: 0
    })
    displayMessage(res.data)
    inputText.value = ''
    fetchContacts()
  } catch (e) {
    ElMessage.error(e.response?.data?.msg || '发送失败')
  } finally {
    sending.value = false
  }
}

const handleEnter = (e) => {
  e.shiftKey ? (inputText.value += '\n') : sendMsg()
}

const handleToolbarMessageSent = (newMsg) => {
  displayMessage(newMsg)
  fetchContacts()
}

const handleTransferHuman = async () => {
  inputText.value = '【请求人工客服介入】\n您好，我遇到了问题需要人工帮助。'
  await sendMsg()
}

const isHumanServiceActive = computed(() => {
  if (currentContact.value?.contactId !== 0) return false
  for (let i = messages.value.length - 1; i >= 0; i--) {
    if (messages.value[i].content.includes('本次人工服务已结束')) return false
    if (messages.value[i].content.includes('【请求人工客服介入】')) return true
  }
  return false
})

const buyDialogVisible = ref(false)
const checkoutBookInfo = ref({})
const checkoutSpecialPrice = ref(0)
const checkoutMsgId = ref(null)

// 特价卡按约定价格结算，免运费。
const checkoutProxyBookInfo = computed(() => {
  if (!checkoutBookInfo.value) return {}
  return { ...checkoutBookInfo.value, price: checkoutSpecialPrice.value }
})

const handlePayCard = async (msg) => {
  const data = typeof msg.extData === 'string' ? JSON.parse(msg.extData) : msg.extData
  if (data.status !== 0 || Date.now() > data.expireTime) return ElMessage.error('该特价卡已失效')

  checkoutSpecialPrice.value = data.customPrice
  checkoutMsgId.value = msg.id
  try {
    const bookRes = await getBookDetail(data.bookId)
    checkoutBookInfo.value = bookRes.data
    buyDialogVisible.value = true
  } catch (e) { ElMessage.error('获取商品信息失败') }
}

const handleCheckoutSuccess = ({ orderId }) => {
  ElMessage.success('专属订单已生成，请尽快完成付款！')
  buyDialogVisible.value = false
  router.push(`/order/${orderId}`)
}

const cashierRef = ref(null)
const pendingFreightMsg = ref(null) // 支付回调需要定位原来的运费卡

const handlePayFreightCard = (msg) => {
  try {
    const data = typeof msg.extData === 'string' ? JSON.parse(msg.extData) : msg.extData
    if (data.status !== 0 || Date.now() > data.expireTime) return ElMessage.error('该运费请求已失效')
    if (!cashierRef.value) return ElMessage.error('收银台组件尚未就绪')

    pendingFreightMsg.value = msg
    cashierRef.value.open({
      mode: 'freight', amount: data.freightFee, orderId: data.orderId,
      extMsgId: msg.id, createTime: new Date(data.createTime).toISOString()
    })
  } catch (error) { ElMessage.error('系统异常') }
}

const onCashierSuccess = async () => {
  if (pendingFreightMsg.value) {
    const msg = pendingFreightMsg.value
    const data = typeof msg.extData === 'string' ? JSON.parse(msg.extData) : msg.extData
    data.status = 1
    msg.extData = JSON.stringify(data)

    try {
      const orderRes = await getActiveChatOrders(currentContact.value.contactId)
      activeOrders.value = orderRes.data || []
    } catch (e) {}
    pendingFreightMsg.value = null
  }
}

const handleRevokeCard = async (msg) => {
  const data = typeof msg.extData === 'string' ? JSON.parse(msg.extData) : { ...msg.extData }
  if (Date.now() - data.createTime < (data.expireTime - data.createTime) / 3) {
    return ElMessage.warning('发送时间太短，暂不可撤销')
  }
  try {
    data.status = 2 // 已撤销
    const newExtData = JSON.stringify(data)
    await request.put('/system/chat/updateExt', { id: msg.id, extData: newExtData })
    msg.extData = newExtData
    ElMessage.success('卡片已成功撤销')
  } catch (e) { ElMessage.error('撤销失败，请稍后重试') }
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messageStreamRef.value) messageStreamRef.value.scrollTop = messageStreamRef.value.scrollHeight
  })
}

const revealOlderMessages = () => {
  const stream = messageStreamRef.value
  const previousHeight = stream?.scrollHeight || 0
  showOlderMessages()
  nextTick(() => {
    if (stream) stream.scrollTop = stream.scrollHeight - previousHeight
  })
}

const getAvatar = (id) => {
  const myInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
  if (Number(id) === Number(myInfo.userId)) {
    return myInfo.avatar ? (myInfo.avatar) : '/avatar.svg'
  }
  return currentContact.value?.contactAvatar ? (currentContact.value.contactAvatar) : '/avatar.svg'
}

const formatTime = (timeStr) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  return `${date.getMonth()+1}-${date.getDate()} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
}

const isOrderRemark = (content) => content && content.includes('【系统提示：我已拍下')
const parseOrderRemark = (content) => {
  const match = content.match(/【系统提示：我已拍下《(.*?)》】\n?(.*)/)
  return match ? { bookName: match[1], remarkText: match[2] } : { bookName: '商品', remarkText: content }
}

const handleSmartBack = () => {
  if (window.history.state && window.history.state.back) router.back()
  else window.opener ? window.close() : router.push('/mall')
}

const openUserHome = (userId) => {
  if (!userId || userId === 0) return ElMessage.info('系统小助手很忙，没有主页哦~')
  const targetPath = userId === myId.value ? '/profile' : `/user/${userId}`
  window.open(router.resolve(targetPath).href, '_blank')
}

onMounted(async () => {
  await fetchContacts()

  if (myId.value) {
    getUserInfo(myId.value).then(res => {
      const userObj = res.data?.data || res.data || res || {}
      myStatus.value = Number(userObj.status || userObj.userStatus || 0)
    }).catch(() => {})
  }

  const targetContactId = route.query.contactId
  if (targetContactId) {
    let targetUser = contacts.value.find(c => c.contactId === Number(targetContactId))
    if (!targetUser) {
      targetUser = { contactId: Number(targetContactId), contactName: '新联系人', unreadCount: 0 }
      contacts.value.unshift(targetUser)
    }
    await selectContact(targetUser)
  }

})

</script>

<style scoped>
.page-top-bar { margin-bottom: 15px; display: flex; align-items: center; }
.back-btn { color: #606266; }
.back-btn:hover { color: #409EFF; }

.chat-hall-container {
  display: flex; height: calc(100vh - 80px); background: #fff;
  border-radius: 8px; box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
  overflow: hidden; margin: 10px auto; max-width: 1200px; border: 1px solid #ebeef5;
}

.chat-sidebar { width: 280px; background: #f8f9fa; border-right: 1px solid #ebeef5; display: flex; flex-direction: column; }
.sidebar-header { padding: 15px 20px; font-weight: bold; color: #303133; border-bottom: 1px solid #ebeef5; background: #f4f4f5; }
.contact-list { flex: 1; overflow-y: auto; }
.load-more-row { display: flex; justify-content: center; padding: 10px 0; color: #409EFF; }
.contact-item { display: flex; padding: 15px; cursor: pointer; transition: 0.2s; border-bottom: 1px solid #f0f2f5; }
.contact-item:hover { background: #ecf5ff; }
.contact-item.active { background: #e1f0ff; }
.avatar-badge :deep(.el-badge__content.is-fixed) { top: 5px; right: 5px; }
.contact-info { flex: 1; margin-left: 12px; min-width: 0; }
.info-top { display: flex; justify-content: space-between; margin-bottom: 5px; }
.info-top .name { font-size: 15px; color: #303133; font-weight: 500; }
.info-top .time { font-size: 12px; color: #909399; }
.info-bottom { font-size: 13px; color: #606266; }
.text-ellipsis { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.chat-empty-state { flex: 1; display: flex; flex-direction: column; justify-content: center; align-items: center; background: #fcfcfd; color: #909399; }
.huge-icon { font-size: 80px; color: #dcdfe6; margin-bottom: 20px; }

.chat-main { flex: 1; display: flex; flex-direction: column; min-width: 400px; }
.chat-header { height: 50px; padding: 0 20px; display: flex; align-items: center; border-bottom: 1px solid #ebeef5; font-size: 16px; font-weight: bold; color: #303133; background: #fff; }

.chat-message-stream { flex: 1; padding: 20px; overflow-y: auto; background: #f5f7fa; }
.message-wrapper { display: flex; margin-bottom: 20px; }
.message-wrapper.is-me { flex-direction: row-reverse; }

.msg-avatar { flex-shrink: 0; transition: transform 0.2s, box-shadow 0.2s; }
.msg-avatar:hover { transform: scale(1.1); box-shadow: 0 2px 8px rgba(0,0,0,0.15); }
.msg-bubble { max-width: 60%; margin: 0 12px; display: flex; flex-direction: column; }
.is-me .msg-bubble { align-items: flex-end; }

.msg-content {
  padding: 10px 14px; border-radius: 8px; font-size: 14px; line-height: 1.5; word-break: break-all;
  background: #fff; color: #303133; box-shadow: 0 1px 3px rgba(0,0,0,0.05);
}
.is-me .msg-content { background: #95ec69;  color: #000; }
.msg-time { font-size: 11px; color: #909399; margin-top: 5px; }

.system-message-card {
  margin: 0 auto; background: rgba(0,0,0,0.08); color: #606266; padding: 6px 15px;
  border-radius: 20px; font-size: 12px; display: flex; align-items: center; gap: 5px;
}

.remark-style { background: linear-gradient(145deg, #fdf6ec, #faecd8) !important; border: 1px solid #e6a23c; color: #e6a23c !important; }
.is-me .remark-style { background: linear-gradient(145deg, #f0f9eb, #e1f3d8) !important; border: 1px solid #67c23a; color: #67c23a !important; }
.remark-header { font-size: 12px; font-weight: bold; margin-bottom: 5px; opacity: 0.8; }
.remark-book { font-size: 14px; font-weight: bold; margin-bottom: 5px; }
.remark-text { font-size: 13px; font-style: italic; color: #606266; }

.chat-input-area { height: 160px; background: #fff; border-top: 1px solid #ebeef5; padding: 10px 20px; display: flex; flex-direction: column; }

:deep(.el-textarea__inner) { border: none; box-shadow: none; padding: 0; font-size: 14px; background: transparent; }
:deep(.el-textarea__inner:focus) { box-shadow: none; }

.action-row { display: flex; justify-content: space-between; align-items: center; margin-top: auto; }
.tip { font-size: 12px; color: #c0c4cc; }
</style>
