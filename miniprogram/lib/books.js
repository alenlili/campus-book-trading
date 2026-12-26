const { origin } = require('./api')

function cover(path) {
  return typeof path === 'string' && /^\/(upload\/|system\/book\/cover\?)/.test(path)
    ? origin + path : ''
}

function card(b) {
  return {
    id: b.id, title: b.title || '未命名图书', author: b.author || '',
    price: b.price, cover: cover(b.coverImage), electronic: b.isElectronic === 1,
    campus: [b.sellerSchool, b.sellerCampus].filter(Boolean).join(' · ')
  }
}

function orderStatus(o) {
  if (o.orderStatus === 3) return '已取消'
  if (o.payStatus !== 1) return '待付款'
  return ['待发货', '待收货', '已完成'][o.orderStatus] || '处理中'
}

function credentials(mode, fields) {
  const account = fields.account.trim()
  const school = (fields.school || '').trim()
  if (!account || !fields.password) throw new Error('请填写账号和密码')
  if (mode === 'phone' && !/^1\d{10}$/.test(account)) throw new Error('请填写 11 位手机号')
  if (mode === 'student' && (!school || school.includes('_'))) throw new Error('请填写学校全名')
  return { username: mode === 'phone' ? account : school + '_' + account, password: fields.password }
}

module.exports = { cover, card, orderStatus, credentials }
