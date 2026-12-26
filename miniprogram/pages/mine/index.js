const api = require('../../lib/api')
const { cover, orderStatus } = require('../../lib/books')

function row(item, favorites) {
  const blocked = favorites && [3, 4].includes(item.relationStatus)
  const listed = !blocked && item.status === 1 && item.stock > 0 && !item.sellerStatus
  return {
    id: item.id, bookId: item.bookId, title: item.bookTitle || '图书已失效',
    image: cover(item.coverImage), blocked,
    status: favorites ? (listed ? '在售' : '暂不可购买') : orderStatus(item),
    price: favorites ? item.price : item.totalAmount,
    note: favorites ? item.folderName : item.createTime
  }
}

Page({
  data: { account: null, tab: 0, tabs: ['我的收藏', '我买到的', '我卖出的'], rows: [], error: '', busy: false },
  onLoad() { this.serial = 0 },
  onShow() { this.load() },
  onPullDownRefresh() { this.load().finally(() => wx.stopPullDownRefresh()) },
  login() { wx.navigateTo({ url: '/pages/login/index' }) },
  select(e) {
    this.setData({ tab: Number(e.currentTarget.dataset.index) })
    this.load()
  },
  async load() {
    const serial = ++this.serial
    const account = api.account()
    this.setData({ account, rows: [], error: '', loading: !!account })
    if (!account) return
    const tab = this.data.tab
    try {
      const items = tab === 0
        ? await api.request('favorite/list')
        : await api.request('order/list', { role: tab === 1 ? 'buyer' : 'seller' })
      if (serial === this.serial) this.setData({ rows: items.map(item => row(item, tab === 0)) })
    } catch (error) {
      if (serial === this.serial) this.setData({ account: api.account(), error: error.message })
    } finally {
      if (serial === this.serial) this.setData({ loading: false })
    }
  },
  open(e) {
    const item = this.data.rows[e.currentTarget.dataset.index]
    if (!item.blocked && item.bookId) wx.navigateTo({ url: '/pages/book/index?id=' + item.bookId })
  },
  async remove(e) {
    if (this.data.busy) return
    this.setData({ busy: true })
    try {
      await api.request('favorite/cancel/' + e.currentTarget.dataset.id, {}, 'DELETE')
      api.changed()
      await this.load()
    } catch (error) {
      api.notify(error)
      if (!api.account()) this.load()
    } finally {
      this.setData({ busy: false })
    }
  },
  async logout() {
    if (this.data.busy) return
    this.setData({ busy: true })
    try {
      await api.logout()
    } catch {
      wx.showToast({ title: '本机已退出，未确认服务端状态', icon: 'none' })
    } finally {
      this.setData({ busy: false, tab: 0 })
      this.load()
    }
  }
})
