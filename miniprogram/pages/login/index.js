const api = require('../../lib/api')
const { credentials } = require('../../lib/books')

Page({
  data: { mode: 'phone', loading: false, error: '' },
  switchMode(e) {
    if (!this.data.loading) this.setData({ mode: e.currentTarget.dataset.mode, error: '' })
  },
  async submit(e) {
    if (this.data.loading) return
    this.setData({ loading: true, error: '' })
    try {
      await api.login(credentials(this.data.mode, e.detail.value))
      wx.navigateBack()
    } catch (error) {
      this.setData({ error: error.message, loading: false })
    }
  }
})
