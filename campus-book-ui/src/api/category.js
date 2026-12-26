import request from '@/utils/request'

export function getCategoryList() {
    return request({
        url: '/system/category/list',
        method: 'get'
    })
}
