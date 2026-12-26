const api = require('../../lib/api')
const { card, cover } = require('../../lib/books')

Page({
  data: { loading: true, busy: false, error: '', liked: false },
  onLoad(query) { this.id = /^\d+$/.test(query.id) ? query.id : null },
  onShow() {
    if (this.version !== api.version()) this.load()
  },
  async load() {
    this.version = api.version()
    this.setData({ loading: true, error: '', liked: false })
    try {
      if (!this.id) throw new Error('图书编号无效')
      const book = await api.request('book/detail/' + this.id)
      if (!book || book.isDeleted || book.sellerStatus === 1) throw new Error('图书已不可见')
      const user = api.account()
      const owner = !!user && String(user.id) === String(book.userId)
      const liked = user && !owner ? await api.request('favorite/check/' + this.id) : false
      const images = [book.coverImage, ...(book.detailImages || '').split(',')].map(cover).filter(Boolean)
      this.setData({
        info: card(book), images, liked, owner, logged: !!user,
        isbn: book.isbn || '', description: book.description || '',
        seller: book.sellerNickname || '校园卖家',
        available: book.status === 1 && book.stock > 0,
        delivery: book.isElectronic ? '电子资料' : ['快递', '面交', '快递或面交'][book.deliverySupport] || '纸质书'
      })
    } catch (e) {
      this.setData({ error: e.message })
    } finally {
      this.setData({ loading: false })
    }
  },
  preview(e) { wx.previewImage({ current: e.currentTarget.dataset.src, urls: this.data.images }) },
  broken(e) { this.setData({ images: this.data.images.filter(url => url !== e.currentTarget.dataset.src) }) },
  async favorite() {
    if (this.data.busy) return
    if (!api.account()) return wx.navigateTo({ url: '/pages/login/index' })
    this.setData({ busy: true })
    const liked = this.data.liked
    try {
      if (liked) await api.request('favorite/cancel/' + this.id, {}, 'DELETE')
      else await api.request('favorite/add', { bookId: this.id }, 'POST')
      this.setData({ liked: !liked })
      api.changed()
      this.version = api.version()
      wx.showToast({ title: liked ? '已取消收藏' : '已收藏', icon: 'success' })
    } catch (e) {
      api.notify(e)
      if (!api.account()) this.setData({ logged: false, liked: false })
    } finally {
      this.setData({ busy: false })
    }
  }
})
