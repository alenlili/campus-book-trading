import { test } from 'node:test'
import assert from 'node:assert/strict'
import { belongsToThread, mergeHistory } from '../src/utils/chatThread.js'

test('两个会话共用收件人时，只展示当前联系人的消息', () => {
  const incoming = { id: 4, fromUserId: 8, toUserId: 1, msgType: 0 }
  assert.equal(belongsToThread(incoming, 1, 8), true)
  assert.equal(belongsToThread(incoming, 1, 9), false)
  assert.equal(belongsToThread(incoming, 1, null), false)
  assert.equal(belongsToThread(incoming, 8, 1), true)
  assert.equal(belongsToThread({ ...incoming, toUserId: 7 }, 1, 8), false)
})

test('系统助手可以使用编号零，社区通知不混入私聊', () => {
  const notice = { fromUserId: 0, toUserId: 1, msgType: 1 }
  assert.equal(belongsToThread(notice, 1, 0), true)
  assert.equal(belongsToThread({ ...notice, msgType: 7 }, 1, 0), false)
})

test('加载历史时的实时推送不会丢失或重复，卡片以新状态为准', () => {
  const history = [{id: 1}, {id: 2, status: 0}]
  const live = [{id: 2, status: 2}, {id: 3}]
  assert.deepEqual(mergeHistory(history, live), [{id: 1}, ...live])
})
