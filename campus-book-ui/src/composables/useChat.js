import { ref, shallowRef } from 'vue'
import { ElNotification } from 'element-plus'
import request from '@/utils/request'
import { sessionInfo } from '@/utils/auth'

const unreadCount = ref(0)
const wsInstance = shallowRef(null)
let retry
let refresh
let sequence = 0

async function initUnreadCount() {
  const id = ++sequence
  try {
    const { data } = await request.get('/system/chat/unread')
    if (id === sequence) unreadCount.value = Number(data) || 0
  } catch { /* 重连后从服务端重新读取 */ }
}

function initWebSocket() {
  const token = localStorage.getItem('token')
  if (!token || wsInstance.value) return
  clearTimeout(retry)
  const url = new URL('/ws/chat', window.location.origin)
  url.protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
  const socket = new WebSocket(url)
  wsInstance.value = socket
  socket.onopen = () => {
    if (wsInstance.value !== socket || token !== localStorage.getItem('token')) return socket.close()
    socket.send(token)
  }
  socket.onmessage = async event => {
    if (token !== localStorage.getItem('token')) return closeWebSocket()
    if (wsInstance.value !== socket) return
    const msg = JSON.parse(event.data)
    if (msg.event === 'ready') {
      // HTTP 升级完成时，服务端还没校验首帧。订阅成功后再补读断线期间的消息。
      window.dispatchEvent(new Event('chat-ready'))
      return initUnreadCount()
    }
    window.dispatchEvent(new CustomEvent('onChatNewMessage', { detail: msg }))
    if (msg.msgType >= 6) return
    // 编辑卡片与新消息共用推送通道，角标以已落库的统计为准。
    clearTimeout(refresh)
    refresh = setTimeout(initUnreadCount, 250)
    ElNotification({
      title: msg.msgType === 1 ? '系统通知' : '收到新消息',
      message: msg.content, type: 'info', duration: 4000
    })
    const me = sessionInfo()
    if (msg.fromUserId === 0 && msg.msgType === 1 && !me.memberId) {
      const { data } = await request.get(`/system/user/info/${me.userId}`)
      if (token !== localStorage.getItem('token')) return
      const updated = { ...me, ...data }
      localStorage.setItem('userInfo', JSON.stringify(updated))
      window.dispatchEvent(new Event('identity-updated'))
    }
  }
  socket.onclose = event => {
    if (wsInstance.value !== socket) return
    wsInstance.value = null
    if (event.code !== 1008 && token === localStorage.getItem('token')) {
      retry = setTimeout(initWebSocket, 5000)
    }
  }
}

function closeWebSocket() {
  clearTimeout(retry)
  clearTimeout(refresh)
  sequence++
  unreadCount.value = 0
  const socket = wsInstance.value
  wsInstance.value = null
  socket?.close()
}

window.addEventListener('auth-cleared', closeWebSocket)
window.addEventListener('storage', event => {
  if (event.key === 'token' && event.oldValue !== event.newValue) {
    closeWebSocket()
    location.reload()
  }
})

export function useChat() {
  return { unreadCount, wsInstance, initWebSocket, closeWebSocket, initUnreadCount }
}
