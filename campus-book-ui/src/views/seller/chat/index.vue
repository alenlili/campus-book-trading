<template>
  <div class="seller-chat-container">
    <el-card shadow="never" class="box-card" body-style="padding: 0; display: flex; height: calc(100vh - 120px);">

      <div class="chat-sidebar">
        <div class="sidebar-header" style="flex-direction: column; align-items: stretch; gap: 15px; padding: 15px;">
          <div style="font-weight: bold; color: #303133; display: flex; justify-content: space-between;">
            <span>客户服务中心</span>
            <el-button size="small" icon="Refresh" circle @click="fetchContacts" />
          </div>
          <el-input v-model="searchUid" placeholder="输入买家UID接入" @keyup.enter="handleManualConnect">
            <template #append><el-button @click="handleManualConnect">接通</el-button></template>
          </el-input>
        </div>

        <div class="contact-list">
          <div v-for="user in visibleContacts" :key="user.contactId" class="contact-item readonly-item">
            <div class="contact-info">
              <div class="info-top" style="margin-bottom: 8px;">
                <span class="name" style="font-weight: bold; color: #303133; font-size: 13px; display: flex; align-items: center; gap: 4px;">
                  {{ user.contactName || '平台买家' }}
                  <span style="font-family: monospace; color: #909399; font-weight: normal;">
                    (UID: {{ 10000 + Number(user.contactId) }})
                  </span>
                  <el-icon
                      style="cursor: pointer; color: #409eff; font-size: 14px;"
                      @click.stop="copyText(String(10000 + Number(user.contactId)))"
                      title="复制UID"
                  >
                    <CopyDocument />
                  </el-icon>
                </span>
              </div>
              <div class="info-bottom" style="display: flex; justify-content: space-between; align-items: center;">
                <el-tag size="small" :type="getStatusType(user)" :effect="getStatusEffect(user)">
                  {{ getStatusText(user) }}
                </el-tag>
                <span v-if="user.hasOrder || Number(user.unreadCount) > 0" style="font-size: 12px; color: #e6a23c; display: flex; align-items: center; gap: 2px;">
                  <el-icon><Shop /></el-icon> 客户
                </span>
              </div>
            </div>
          </div>
          <el-empty v-if="contacts.length === 0" description="暂无买家咨询" :image-size="60" />
          <div class="load-more-row" v-if="hiddenContactCount > 0">
            <el-button link type="primary" @click="showMoreContacts">查看更多会话 ({{ hiddenContactCount }})</el-button>
          </div>
        </div>
      </div>

      <div class="chat-main" v-if="currentContact">
        <div class="chat-header" style="display: flex; justify-content: space-between; align-items: center;">
          <span class="chat-title">
            正在与 {{ currentContact.contactName || '买家' }} (UID: {{ 10000 + Number(currentContact.contactId) }}) 通话
          </span>
          <el-button
              size="small"
              :type="isCurrentProcessing ? 'warning' : 'default'"
              @click="toggleProcessingStatus"
          >
            {{ isCurrentProcessing ? '取消挂起 (恢复常规)' : '📌 挂起 (标记处理中)' }}
          </el-button>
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
              <el-avatar class="msg-avatar" :size="36" :src="getAvatar(msg.fromUserId)" />
              <div class="msg-bubble">

                <div class="msg-content remark-style" v-if="isOrderRemark(msg.content)">
                  <div class="remark-header"><el-icon><ShoppingCart /></el-icon> 拍下提醒</div>
                  <div class="remark-book">《{{ parseOrderRemark(msg.content).bookName }}》</div>
                  <div class="remark-text">"{{ parseOrderRemark(msg.content).remarkText }}"</div>
                </div>

                <PrivateAttachment v-else-if="msg.msgType === 4 || msg.msgType === 5" :message="msg" />

                <template v-else-if="msg.msgType === 3">
                  <FreightCard :msg="msg" :myUserId="myUserId" @revoke="handleRevokeCard" />
                </template>

                <div class="msg-content" v-else>{{ msg.content }}</div>

                <div class="msg-time">
                  <span v-if="msg.fromUserId === myUserId" :style="{ color: msg.isRead === 1 ? '#c0c4cc' : '#409EFF', marginRight: '5px' }">
                    {{ msg.isRead === 1 ? '已读' : '未读' }}
                  </span>
                  {{ formatTime(msg.createTime) }}
                </div>
              </div>
            </template>
          </div>
        </div>

        <div class="chat-input-area">
          <div class="toolbar" style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px;">
            <div class="left-tools" style="display: flex; gap: 15px;">
              <el-upload action="/system/file/upload" :headers="uploadHeaders" :data="{ module: 'message' }" :show-file-list="false" accept="image/*" :on-success="(res, file) => handleMediaSuccess(res, file, 4)">
                <el-icon class="tool-icon" title="发送图片"><Picture /></el-icon>
              </el-upload>
              <el-upload action="/system/file/upload" :headers="uploadHeaders" :data="{ module: 'message' }" :show-file-list="false" accept=".pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.zip" :on-success="(res, file) => handleMediaSuccess(res, file, 5)">
                <el-icon class="tool-icon" title="发送文件"><Goods /></el-icon>
              </el-upload>
            </div>
            <div class="right-tools">
              <el-button type="warning" plain size="small" :disabled="!canSendFreightCard" @click="openFreightDialog">
                <el-icon><Van /></el-icon> 补充运费
              </el-button>
            </div>
          </div>

          <el-input v-model="inputText" type="textarea" :rows="3" placeholder="按 Enter 发送，Shift + Enter 换行..." resize="none" @keydown.enter.prevent="handleEnter" />
          <div class="action-row" style="text-align: right; margin-top: 10px;">
            <el-button type="primary" :disabled="!inputText.trim()" @click="sendMsg" :loading="sending">发送 (Enter)</el-button>
          </div>
        </div>
      </div>

      <div class="chat-empty-state" v-else style="flex: 1; display: flex; flex-direction: column; justify-content: center; align-items: center;">
        <el-icon style="font-size: 60px; color: #dcdfe6;"><ChatLineRound /></el-icon>
        <p style="color: #909399; margin-top: 15px;">在左侧输入买家UID开始会话</p>
      </div>

      <TradeSidebar
          v-if="currentContact && activeOrders.length > 0"
          :orders="activeOrders"
          :my-user-id="myUserId"
      />
    </el-card>

    <el-dialog v-model="freightDialogVisible" title="🚚 向买家发起补充运费" width="500px" destroy-on-close append-to-body>
      <el-form label-width="90px" label-position="left">
        <el-form-item label="选择订单" required>
          <el-select v-model="freightForm.orderId" placeholder="请选择需要补邮的订单" style="width: 100%;">
            <el-option v-for="order in mySellingOrders" :key="order.id" :label="`《${order.bookTitle}》- 尾号: ${order.orderSn.slice(-4)}`" :value="order.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="补充金额" required>
          <el-input-number v-model="freightForm.freightFee" :min="0.01" :precision="2" :step="1" style="width: 200px;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="freightDialogVisible = false">取消</el-button>
        <el-button type="warning" @click="submitFreightCard">发送补邮请求</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { useChatThread } from '@/composables/useChatThread'
import PrivateAttachment from '@/components/PrivateAttachment.vue'
import { ref, onMounted, nextTick, computed } from 'vue'
import { getConversations, sendMessage } from '@/api/message'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import { Picture, Goods, InfoFilled, ChatLineRound, Shop, ShoppingCart, Van, CopyDocument } from '@element-plus/icons-vue'
import FreightCard from '@/components/Message/FreightCard.vue'
import TradeSidebar from "@/components/Message/TradeSidebar.vue";
import { useVisibleWindow } from '@/composables/useListWindow'

const myUserId = computed(() => {
  const info = localStorage.getItem('userInfo')
  return info ? JSON.parse(info).userId : null
})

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

const freightDialogVisible = ref(false)
const freightForm = ref({ orderId: null, freightFee: 0 })

const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { 'Authorization': token.startsWith('Bearer') ? token : `Bearer ${token}` } : {}
})

const searchUid = ref('')

// 处理中标记只保存在当前浏览器。
const processingUids = ref(JSON.parse(localStorage.getItem('seller_processing_uids') || '[]'))

const isCurrentProcessing = computed(() => {
  if (!currentContact.value) return false
  return processingUids.value.includes(currentContact.value.contactId)
})

const toggleProcessingStatus = () => {
  const targetId = currentContact.value.contactId
  if (isCurrentProcessing.value) {
    processingUids.value = processingUids.value.filter(id => id !== targetId)
  } else {
    processingUids.value.push(targetId)
  }
  localStorage.setItem('seller_processing_uids', JSON.stringify(processingUids.value))
}

const getStatusText = (user) => {
  if (processingUids.value.includes(user.contactId)) return '处理中'
  if (Number(user.unreadCount || 0) > 0) return '未回复'
  return '已回复'
}

const getStatusType = (user) => {
  if (processingUids.value.includes(user.contactId)) return 'warning'
  if (Number(user.unreadCount || 0) > 0) return 'danger'
  return 'info'
}

const getStatusEffect = (user) => {
  if (processingUids.value.includes(user.contactId) || Number(user.unreadCount || 0) > 0) return 'dark'
  return 'plain'
}

const handleManualConnect = async () => {
  if (!searchUid.value.trim()) return

  const targetId = Number(searchUid.value)
  if (isNaN(targetId)) return ElMessage.warning('请输入正确的 UID 数字')

  const realId = targetId > 10000 ? targetId - 10000 : targetId

  if (realId === myUserId.value) return ElMessage.warning('不能和自己发起对话哦')
  if (realId === 0) return ElMessage.warning('请前往买家端联系系统小助手')

  let existUser = contacts.value.find(c => c.contactId === realId)

  if (!existUser) {
    existUser = {
      contactId: realId,
      contactName: '新接入买家',
      unreadCount: 0,
      hasOrder: false
    }
    contacts.value.unshift(existUser)
  }

  await selectContact(existUser)
  searchUid.value = ''
}

let contactRequestId = 0
const fetchContacts = async () => {
  const id = ++contactRequestId
  try {
    const res = await getConversations()
    if (id !== contactRequestId) return
    contacts.value = (res.data || []).filter(c => c.contactId !== 0)
  } catch (e) {
    ElMessage.error('拉取咨询列表失败')
  }
}

const { loadContact, displayMessage } = useChatThread({
  myUserId, currentContact, messages, activeOrders, fetchContacts,
  resetMessageWindow, scrollToBottom: () => scrollToBottom()
})

const selectContact = loadContact

const sendMsg = async () => {
  if (!inputText.value.trim() || !currentContact.value) return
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
  if (e.shiftKey) inputText.value += '\n'
  else sendMsg()
}

const handleMediaSuccess = async (res, file, msgType) => {
  if (res.code === 200) {
    const payload = {
      toUserId: currentContact.value.contactId,
      content: msgType === 4 ? '[图片]' : '[文件]',
      msgType: msgType,
      extData: JSON.stringify({ url: res.data, fileName: file.name })
    }
    const sendRes = await sendMessage(payload)
    displayMessage(sendRes.data)
    fetchContacts()
  }
}

const isOrderRemark = (content) => content && content.includes('【系统提示：我已拍下')
const parseOrderRemark = (content) => {
  const match = content.match(/【系统提示：我已拍下《(.*?)》】\n?(.*)/)
  return match ? { bookName: match[1], remarkText: match[2] } : { bookName: '商品', remarkText: content }
}

const mySellingOrders = computed(() => {
  if (!activeOrders.value) return []
  return activeOrders.value.filter(order =>
      Number(order.sellerId) === Number(myUserId.value) &&
      order.orderStatus === 0 && order.payStatus === 1 && order.deliveryMethod !== 1
  )
})

const canSendFreightCard = computed(() => mySellingOrders.value.length > 0)

const openFreightDialog = () => {
  freightForm.value = { orderId: null, freightFee: 0 }
  freightDialogVisible.value = true
}

const submitFreightCard = async () => {
  const selectedOrder = mySellingOrders.value.find(o => o.id === freightForm.value.orderId)
  if (!selectedOrder || freightForm.value.freightFee <= 0) return ElMessage.warning('信息填写不完整')

  const payload = {
    toUserId: currentContact.value.contactId,
    content: '[补充运费卡]',
    msgType: 3,
    extData: JSON.stringify({
      orderId: selectedOrder.id,
      orderSn: selectedOrder.orderSn,
      bookTitle: selectedOrder.bookTitle,
      freightFee: freightForm.value.freightFee,
      createTime: Date.now(),
      expireTime: Date.now() + 5 * 60 * 1000,
      status: 0
    })
  }

  try {
    const res = await sendMessage(payload)
    displayMessage(res.data)
    freightDialogVisible.value = false
    ElMessage.success('邮费补充请求已发出')
  } catch (e) {
    ElMessage.error('发送失败')
  }
}

const handleRevokeCard = async (msg) => {
  const data = typeof msg.extData === 'string' ? JSON.parse(msg.extData) : { ...msg.extData }
  data.status = 2
  const newExtData = JSON.stringify(data)
  try {
    await request.put('/system/chat/updateExt', { id: msg.id, extData: newExtData })
    msg.extData = newExtData
    ElMessage.success('卡片已撤销')
  } catch (e) {
    ElMessage.error('撤销失败')
  }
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

const formatTime = (timeStr) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  return `${date.getMonth()+1}-${date.getDate()} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
}

const getAvatar = (id) => {
  if (Number(id) === Number(myUserId.value)) {
    const myInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
    return myInfo.avatar ? (myInfo.avatar) : '/avatar.svg'
  }
  return currentContact.value?.contactAvatar ? (currentContact.value.contactAvatar) : '/avatar.svg'
}

const copyText = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('UID 已复制到剪贴板')
  } catch (e) {
    ElMessage.error('复制失败，请手动选择复制')
  }
}

onMounted(() => {
  fetchContacts()
})

</script>

<style scoped>
.seller-chat-container { padding: 15px; }
.chat-sidebar { width: 280px; border-right: 1px solid #ebeef5; display: flex; flex-direction: column; background: #fafafa;}
.sidebar-header { border-bottom: 1px solid #ebeef5; }
.contact-list { flex: 1; overflow-y: auto; }
.load-more-row { display: flex; justify-content: center; padding: 10px 0; color: #409EFF; }

.contact-item.readonly-item { padding: 15px; border-bottom: 1px solid #f0f2f5; cursor: default !important; transition: background 0.2s; }
.contact-item.readonly-item:hover { background: transparent !important; }
.contact-info { flex: 1; overflow: hidden; display: flex; flex-direction: column; justify-content: center; }

.chat-main { flex: 1; display: flex; flex-direction: column; }
.chat-header { padding: 15px 20px; font-weight: bold; font-size: 16px; border-bottom: 1px solid #ebeef5; }
.chat-message-stream { flex: 1; padding: 20px; overflow-y: auto; background: #f5f7fa; }
.chat-input-area { padding: 15px; background: #fff; border-top: 1px solid #ebeef5; }
.tool-icon { font-size: 20px; color: #606266; cursor: pointer; }
.tool-icon:hover { color: #409eff; }

.message-wrapper { display: flex; gap: 10px; margin-bottom: 15px; }
.message-wrapper.is-me { flex-direction: row-reverse; }
.msg-bubble { background: #fff; padding: 10px 15px; border-radius: 8px; max-width: 60%; line-height: 1.5; color: #303133; position: relative;}
.is-me .msg-bubble { background: #ecf5ff; }
.msg-time { font-size: 11px; color: #909399; margin-top: 5px; text-align: right; }
</style>
