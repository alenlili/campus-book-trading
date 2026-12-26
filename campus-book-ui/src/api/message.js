import request from '@/utils/request'

// 发送走 HTTP，在线接收走 WebSocket。
export function sendMessage(data) {
    return request({ url: '/system/chat/send', method: 'post', data })
}

// 获取与某人的聊天记录
export function getChatHistory(targetUserId) {
    return request({ url: `/system/chat/history/${targetUserId}`, method: 'get' })
}

export function markMessageRead(id) {
    return request.put(`/system/chat/read/${id}`)
}

// 获取左侧联系人/会话列表
export function getConversations() {
    return request({ url: '/system/chat/conversations', method: 'get' })
}

// 获取聊天对象相关的“进行中订单” (右侧悬浮窗使用)
export function getActiveChatOrders(targetUserId) {
    return request({ url: `/system/order/activeChatOrders/${targetUserId}`, method: 'get' })
}
