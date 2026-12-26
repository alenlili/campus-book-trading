import { onMounted, onUnmounted } from 'vue'
import { getChatHistory, getActiveChatOrders, markMessageRead } from '@/api/message'
import { belongsToThread, mergeHistory } from '@/utils/chatThread'
import { useChat } from './useChat'

export function useChatThread({ myUserId, currentContact, messages, activeOrders, fetchContacts, resetMessageWindow, scrollToBottom }) {
  const { initUnreadCount } = useChat()
  let requestId = 0
  let incoming = null

  function displayMessage(message) {
    if (!belongsToThread(message, myUserId.value, currentContact.value?.contactId)) return false
    incoming?.push(message)
    const index = messages.value.findIndex(item => item.id === message.id)
    if (index !== -1) messages.value[index] = message
    else {
      messages.value.push(message)
      scrollToBottom()
    }
    return true
  }

  async function loadContact(user) {
    const id = ++requestId
    if (currentContact.value?.contactId !== user.contactId) {
      messages.value = []
      activeOrders.value = []
    }
    currentContact.value = user
    const updates = []
    incoming = updates
    const [history, orders] = await Promise.allSettled([
      getChatHistory(user.contactId),
      user.contactId === 0 ? null : getActiveChatOrders(user.contactId)
    ])
    if (id !== requestId) return
    incoming = null
    if (history.status === 'fulfilled') {
      messages.value = mergeHistory(history.value.data || [], updates)
      user.unreadCount = 0
      resetMessageWindow()
      scrollToBottom()
      initUnreadCount()
    }
    activeOrders.value = orders.status === 'fulfilled' ? orders.value?.data || [] : []
  }

  async function receive({ detail: message }) {
    if (message.msgType >= 6) return
    if (displayMessage(message) && message.toUserId === myUserId.value && !document.hidden && message.isRead === 0) {
      try {
        await markMessageRead(message.id)
        initUnreadCount()
      } catch {
        // 再次打开会话时，历史接口会同步已读状态。
      }
    }
    fetchContacts()
  }

  async function refresh() {
    if (document.hidden) return
    const current = currentContact.value
    if (current) await loadContact(current)
    fetchContacts()
  }

  onMounted(() => {
    window.addEventListener('onChatNewMessage', receive)
    window.addEventListener('chat-ready', refresh)
    document.addEventListener('visibilitychange', refresh)
  })

  onUnmounted(() => {
    requestId++
    window.removeEventListener('onChatNewMessage', receive)
    window.removeEventListener('chat-ready', refresh)
    document.removeEventListener('visibilitychange', refresh)
  })

  return { displayMessage, loadContact }
}
