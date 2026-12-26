import  request from '@/utils/request'

// 加入收藏/想要
export function addFavorite(data) {
    return request({
        url: '/system/favorite/add',
        method: 'post',
        data: data
    })

}
// 取消收藏/想要 (根据书籍ID)
export function cancelFavorite(bookId) {
    return request({
        url: `/system/favorite/cancel/${bookId}`,
        method: 'delete'
    })
}

export function checkFavorite(bookId) {
    return request({
        url: `/system/favorite/check/${bookId}`,
        method: 'get'
    })
}
