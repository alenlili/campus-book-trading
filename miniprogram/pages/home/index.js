const api = require('../../lib/api')
const { card } = require('../../lib/books')

Page({
  data: {
    books: [], loading: true, error: '', page: 1, total: 0, more: false,
    sorts: ['最新上架', '为你推荐', '热门', '价格 ↑', '价格 ↓'], sort: 0,
    schools: ['全部学校'], school: 0, campuses: ['全部校区'], campus: 0,
    categories: [{ name: '全部分类' }], category: 0,
    types: ['全部形式', '纸质书', '电子资料'], type: 0, official: false
  },
  onLoad() {
    this.serial = 0
    this.keyword = ''
    this.locations = []
    this.loadFilters()
  },
  onShow() {
    if (this.version !== api.version()) this.load(1)
  },
  async loadFilters() {
    try {
      const [locations, categories] = await Promise.all([
        api.request('book/campuses'), api.request('category/list')
      ])
      this.locations = locations
      this.setData({
        schools: ['全部学校', ...new Set(locations.map(item => item.school))],
        categories: [{ name: '全部分类' }, ...categories]
      })
    } catch (e) {
      api.notify(e)
    }
  },
  onPullDownRefresh() {
    this.setData({ school: 0, campus: 0, category: 0, campuses: ['全部校区'] })
    Promise.all([this.loadFilters(), this.load(1)]).finally(() => wx.stopPullDownRefresh())
  },
  input(e) { this.draft = e.detail.value.trim() },
  search() {
    this.keyword = this.draft || ''
    this.load(1)
  },
  select(e) {
    const key = e.currentTarget.dataset.key
    const value = Number(e.detail.value)
    const patch = { [key]: value }
    if (key === 'school') {
      const name = this.data.schools[value]
      patch.campus = 0
      patch.campuses = ['全部校区', ...this.locations.filter(o => o.school === name && o.campus).map(o => o.campus)]
    }
    this.setData(patch)
    this.load(1)
  },
  official() {
    this.setData({ official: !this.data.official })
    this.load(1)
  },
  sort(e) {
    this.setData({ sort: Number(e.currentTarget.dataset.index) })
    this.load(1)
  },
  async load(page) {
    const serial = ++this.serial
    this.version = api.version()
    const d = this.data
    const params = { page, size: 12, keyword: this.keyword, official: d.official,
      sort: ['latest', 'recommend', 'hot', 'priceAsc', 'priceDesc'][d.sort] }
    if (d.category) params.categoryId = d.categories[d.category].id
    if (d.type) params.isElectronic = d.type - 1
    if (d.school) params.school = d.schools[d.school]
    if (d.campus) params.campus = d.campuses[d.campus]
    this.setData({ loading: true, error: '', books: [], page })
    try {
      const result = await api.request('book/search', params)
      if (serial !== this.serial) return
      this.setData({ books: result.records.map(card),
        total: result.total, more: page * 12 < result.total })
    } catch (error) {
      if (serial === this.serial) this.setData({ error: error.message })
    } finally {
      if (serial === this.serial) this.setData({ loading: false })
    }
  },
  turn(e) {
    this.load(this.data.page + Number(e.currentTarget.dataset.delta))
    wx.pageScrollTo({ scrollTop: 0, duration: 180 })
  },
  open(e) { wx.navigateTo({ url: '/pages/book/index?id=' + e.currentTarget.dataset.id }) },
  broken(e) {
    const index = this.data.books.findIndex(book => String(book.id) === String(e.currentTarget.dataset.id))
    if (index >= 0) this.setData({ ['books[' + index + '].cover']: '' })
  }
})
