import request from '@/utils/request'

export function doRelationAction(data) {
    return request({ url: '/system/relation/action', method: 'post', data })
}

export function getRelationStatus(targetId) {
    return request({ url: `/system/relation/status/${targetId}`, method: 'get' })
}

export function getRelationList(params) {
    return request({ url: '/system/relation/list', method: 'get', params })
}

// 获取黑名单列表
export function getBlacklist() {
    return request({ url: '/system/relation/blacklist', method: 'get' })
}
