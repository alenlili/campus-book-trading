import request from '@/utils/request'

// 提交评价 (双盲接口)
export function submitReviewApi(data) {
    return request({ url: '/system/review/submit', method: 'post', data })
}

// 追加评价 (追评)
export function appendReviewApi(data) {
    return request({ url: '/system/review/append', method: 'post', data })
}

// 获取评价
export function getUserReviewListApi(params) {
    return request({ url: '/system/review/list/user', method: 'get', params })
}
