const test = require('node:test')
const assert = require('node:assert/strict')
const { cover, card, orderStatus, credentials } = require('../lib/books')
const api = require('../lib/api')

test('学号保留前导零，密码不裁剪', () => {
  assert.deepEqual(credentials('student', { school: ' 示例大学 ', account: '0042', password: ' x ' }),
    { username: '示例大学_0042', password: ' x ' })
  assert.throws(() => credentials('phone', { account: '123', password: 'x' }))
})

test('卡片排除下载地址和外部跟踪图片', () => {
  assert.equal(cover('https://other.invalid/a.jpg'), '')
  assert.equal(cover('/upload/book/a.jpg'), api.origin + '/upload/book/a.jpg')
  assert.equal('fileUrl' in card({ fileUrl: 'private' }), false)
})

test('已取消的未付款订单不显示为待付款', () => {
  assert.equal(orderStatus({ orderStatus: 3, payStatus: 0 }), '已取消')
  assert.equal(orderStatus({ orderStatus: 1, payStatus: 1 }), '待收货')
})

test('服务端退出失败也清除本次会话', async t => {
  const token = require('node:crypto').randomUUID()
  t.after(() => { delete global.wx })
  global.wx = { request(options) {
    if (options.url.endsWith('/login')) {
      options.success({ statusCode: 200, data: { code: 200, data: { token, nickname: '读者' } } })
    } else {
      assert.equal(options.header.Authorization, 'Bearer ' + token)
      options.fail()
    }
  } }
  await api.login({})
  assert.equal(api.account().nickname, '读者')
  await assert.rejects(api.logout(), /无法连接/)
  assert.equal(api.account(), null)
})
