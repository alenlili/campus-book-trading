<template>
  <div class="admin-chat-container">
    <el-card shadow="never" class="box-card">
      <div style="display: flex; height: 650px;">

        <div class="user-list">

          <div class="list-header">客服控制台</div>

          <div style="padding: 15px; border-bottom: 1px solid #ebeef5; background: #fafafa;">
            <div style="font-size: 12px; color: #909399; margin-bottom: 8px;">主动定向接待：</div>
            <el-input v-model="searchUserId" placeholder="输入用户UID" @keyup.enter="handleManualInput">
              <template #append><el-button @click="handleManualInput">接待</el-button></template>
            </el-input>
          </div>

          <div style="padding: 10px 15px; font-size: 13px; font-weight: bold; color: #606266; display: flex; justify-content: space-between; align-items: center;">
            <span>连接列表</span>
            <el-button size="small" icon="Refresh" circle @click="loadSessions" />
          </div>

          <div style="flex: 1; overflow-y: auto;">
            <div
                v-for="session in visibleSessions" :key="session.contactId"
                class="simple-session-item"
                :class="{ active: servingUserId === session.contactId }"
                @click="startService(session.contactId)"
            >
              <div class="uid-text">UID: {{ session.contactId }}</div>
              <el-tag size="small" :type="session.status === 0 ? 'danger' : (session.status === 1 ? 'success' : 'info')" :effect="session.status === 0 ? 'dark' : 'plain'">
                {{ session.status === 0 ? '待接入' : (session.status === 1 ? '服务中' : '已结束') }}
              </el-tag>
            </div>
            <el-empty v-if="sessionList.length === 0" description="暂无人工请求" :image-size="60" />
            <div class="load-more-row" v-if="hiddenSessionCount > 0">
              <el-button link type="primary" @click="showMoreSessions">查看更多会话 ({{ hiddenSessionCount }})</el-button>
            </div>
          </div>
        </div>

        <div class="chat-panel" v-if="servingUserId">
          <div class="chat-history" ref="adminMsgRef">
            <div class="load-more-row" v-if="hiddenMessageCount > 0">
              <el-button link type="primary" @click="revealOlderMessages">加载更早消息 ({{ hiddenMessageCount }})</el-button>
            </div>
            <div v-for="msg in visibleMessages" :key="msg.id" class="msg-wrapper" :class="{ 'is-admin': msg.fromUserId === 0 }">
              <el-avatar :size="36" v-if="msg.fromUserId !== 0" src="/avatar.svg" />
              <div class="msg-bubble" :class="{ 'admin-bubble': msg.fromUserId === 0 }">
                <PrivateAttachment v-if="msg.msgType === 4 || msg.msgType === 5" :message="msg" />
                <template v-else>{{ msg.content }}</template>
                <div style="font-size: 11px; margin-top: 5px; opacity: 0.8;" :style="{ textAlign: msg.fromUserId === 0 ? 'right' : 'left' }">
                  <span v-if="msg.fromUserId === 0" style="margin-right: 5px; font-weight: bold;">
                    {{ msg.isRead === 1 ? '已读' : '未读' }}
                  </span>
                  {{ formatTime(msg.createTime) }}
                </div>
              </div>
              <el-avatar :size="36" v-if="msg.fromUserId === 0" style="background: #f56c6c;">官方</el-avatar>
            </div>
          </div>
          <div style="padding: 10px 20px; background: #fff; border-bottom: 1px solid #ebeef5; display: flex; justify-content: space-between; align-items: center;">
            <span style="font-weight: bold; color: #303133;">与 UID: {{ servingUserId }} 的会话中</span>
            <el-button type="danger" plain size="small" @click="endService">结束接待</el-button>
          </div>
          <div class="chat-input">
            <el-input v-model="inputText" type="textarea" :rows="3" placeholder="回复用户..." @keyup.enter.prevent="replyUser" />
            <div style="text-align: right; margin-top: 10px;">
              <el-button type="primary" @click="replyUser" :loading="sending">发送回复</el-button>
            </div>
          </div>
        </div>

        <div class="empty-panel" v-else>
          <el-empty description="输入用户UID开始人工接待" />
        </div>

      </div>
    </el-card>
  </div>
</template>

<script setup>
import PrivateAttachment from '@/components/PrivateAttachment.vue'
import { ref, nextTick, onMounted, onUnmounted } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import { useVisibleWindow } from '@/composables/useListWindow'

const searchUserId = ref('')
const servingUserId = ref(null)
const messages = ref([])
const inputText = ref('')
const sending = ref(false)
const adminMsgRef = ref(null)
let pollTimer = null

const sessionList = ref([])
const {
  visibleList: visibleSessions,
  hiddenCount: hiddenSessionCount,
  showMore: showMoreSessions
} = useVisibleWindow(sessionList, { initial: 40, step: 40 })
const {
  visibleList: visibleMessages,
  hiddenCount: hiddenMessageCount,
  showMore: showOlderMessages,
  resetWindow: resetMessageWindow
} = useVisibleWindow(messages, { initial: 80, step: 80, fromEnd: true })

const loadSessions = async () => {
  try {
    const res = await request.get('/system/admin/chat/sessions')
    sessionList.value = res.data || []
  } catch (e) {}
}

const handleManualInput = () => {
  if (!searchUserId.value) return
  startService(Number(searchUserId.value))
}

const startService = async (userId) => {
  servingUserId.value = userId
  await fetchHistory()
  resetMessageWindow()
  loadSessions()

  if (pollTimer) clearInterval(pollTimer)
  pollTimer = setInterval(fetchHistory, 3000)
}

const formatTime = (timeStr) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  return `${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
}

const fetchHistory = async () => {
  if (!servingUserId.value) return
  try {
    const res = await request.get(`/system/admin/chat/history/${servingUserId.value}`)
    // 轮询时仅在消息增加后滚动，方便客服查看历史记录。
    if (res.data && res.data.length > messages.value.length) {
      messages.value = res.data
      scrollToBottom()
    } else {
      messages.value = res.data || []
    }
  } catch (e) {}
}

const replyUser = async () => {
  if (!inputText.value.trim()) return
  sending.value = true
  try {
    await request.post('/system/admin/chat/reply', {
      toUserId: servingUserId.value,
      content: inputText.value
    })
    inputText.value = ''
    await fetchHistory()
    scrollToBottom()
  } catch (e) {
    ElMessage.error('回复失败')
  } finally {
    sending.value = false
  }
}

const scrollToBottom = () => {
  nextTick(() => {
    if (adminMsgRef.value) {
      adminMsgRef.value.scrollTop = adminMsgRef.value.scrollHeight
    }
  })
}
const revealOlderMessages = () => {
  const stream = adminMsgRef.value
  const previousHeight = stream?.scrollHeight || 0
  showOlderMessages()
  nextTick(() => {
    if (stream) stream.scrollTop = stream.scrollHeight - previousHeight
  })
}
const endService = async () => {
  try {
    await request.post('/system/admin/chat/end', { toUserId: servingUserId.value })
    ElMessage.success('已结束本次接待')
    servingUserId.value = null
    messages.value = []
    if (pollTimer) clearInterval(pollTimer)
  } catch (e) {
    ElMessage.error('操作失败')
  }
}


onMounted(() => {
  loadSessions()
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.box-card { padding: 0; }
.user-list { width: 250px; border-right: 1px solid #ebeef5; display: flex; flex-direction: column; }
.list-header { padding: 15px; font-weight: bold; border-bottom: 1px solid #ebeef5; display: flex; justify-content: space-between; }
.chat-panel { flex: 1; display: flex; flex-direction: column; }
.chat-history { flex: 1; padding: 20px; overflow-y: auto; background: #f5f7fa; }
.chat-input { padding: 15px; border-top: 1px solid #ebeef5; background: #fff; }
.empty-panel { flex: 1; display: flex; justify-content: center; align-items: center; }

.msg-wrapper { display: flex; gap: 10px; margin-bottom: 15px; }
.msg-wrapper.is-admin { justify-content: flex-end; }
.msg-bubble { background: #fff; padding: 10px 15px; border-radius: 8px; max-width: 60%; line-height: 1.5; color: #303133; }
.admin-bubble { background: #f56c6c; color: #fff; }
.simple-session-item { display: flex; justify-content: space-between; align-items: center; padding: 12px 15px; border-bottom: 1px solid #f0f2f5; cursor: pointer; transition: background 0.2s; }
.simple-session-item:hover { background: #f5f7fa; }
.simple-session-item.active { background: #ecf5ff; border-left: 3px solid #409eff; }
.uid-text { font-size: 13px; font-family: monospace; font-weight: bold; color: #303133; }
.load-more-row { display: flex; justify-content: center; padding: 10px 0; color: #409EFF; }
</style>
