import request from '@/utils/request'

// 发布一二手书/电子书
export function publishBook(data) {
    return request({
        url: '/system/book/publish',
        method: 'post',
        data: data
    })
}

// 获取商城书籍列表
export function searchBooks(params) {
    return request.get('/system/book/search', { params })
}

export function getBookCampuses() {
    return request.get('/system/book/campuses')
}

export function getBookList() {
    return request({
        url: '/system/book/list',
        method: 'get'
    })
}
// 获取书籍详情
export function getBookDetail(id) {
    return request({
        url: `/system/book/detail/${id}`,
        method: 'get'
    })
}
// 获取某用户的发布列表
export function getUserBooks(userId) {
    return request({
        url: `/system/book/user/${userId}`,
        method: 'get'
    })
}

// 卖家下架商品
export function offlineBook(id) {
    return request({
        url: `/system/book/offline/${id}`,
        method: 'put'
    })
}
