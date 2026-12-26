// 系统助手的账号是 0，与尚未选择联系人不同。
export function belongsToThread(message, userId, contactId) {
  if (contactId == null || userId == null || !message || message.msgType >= 6) return false
  return (message.fromUserId === contactId && message.toUserId === userId) ||
    (message.fromUserId === userId && message.toUserId === contactId)
}

// 读取历史期间也可能收到推送。同一条卡片保留后到的状态，以消息编号去重。
export function mergeHistory(history, incoming) {
  const messages = new Map(history.map(item => [item.id, item]))
  for (const item of incoming) messages.set(item.id, item)
  return [...messages.values()]
}
