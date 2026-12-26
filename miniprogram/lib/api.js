const origin = require('../config').apiOrigin.replace(/\/+$/, '')
let session = null
let revision = 0

function clear() {
  session = null
  revision++
}

function request(path, data = {}, method = 'GET') {
  const current = session
  const header = current ? { Authorization: 'Bearer ' + current.token } : {}
  return new Promise((resolve, reject) => {
    wx.request({
      url: origin + '/system/' + path, header, data, method, timeout: 12000,
      success({ statusCode, data: body }) {
        if (current !== session) return reject(new Error('账号已切换，请刷新'))
        const code = body && body.code
        if (current && (statusCode === 401 || code === 401)) {
          clear()
          return reject(new Error('登录已过期，请重新登录'))
        }
        if (statusCode === 200 && code === 200) return resolve(body.data)
        const msg = code >= 400 && code < 500 && typeof body.msg === 'string' && body.msg.length < 64
        reject(new Error(msg ? body.msg : '请求失败，请稍后重试'))
      },
      fail() { reject(new Error('无法连接书市，请检查网络')) }
    })
  })
}

async function login(data) {
  const user = await request('user/login', data, 'POST')
  if (!user || !user.token) throw new Error('登录信息无效')
  session = { token: user.token, nickname: user.nickname || '同学', id: user.userId }
  revision++
}

async function logout() {
  try {
    await request('user/logout', {}, 'POST')
  } finally {
    clear()
  }
}

module.exports = {
  origin, request, login, logout,
  account: () => session && { nickname: session.nickname, id: session.id },
  version: () => revision,
  changed: () => { revision++ },
  notify: error => wx.showToast({ title: error.message, icon: 'none' })
}
