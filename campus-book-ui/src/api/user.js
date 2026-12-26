import request from '@/utils/request'

export function register(data) {
    return request({
        url: '/system/user/register',
        method: 'post',
        data: data
    })
}

export function login(data) {
    return request({
        url: '/system/user/login',
        method: 'post',
        data: data
    })
}

export function adminLogin(data) {
    return request({
        url: '/system/user/adminLogin',
        method: 'post',
        data: data
    })
}

// 获取目标用户信息
export function getUserInfo(id) {
    return request({
        url: `/system/user/info/${id}`,
        method: 'get'
    })
}

/**
 * 更新个人基础资料与外显身份标签
 * @param {Object} data 包含 nickname, bio, avatar等字段
 */
export function updateProfile(data) {
    return request({
        url: '/system/user/updateProfile',
        method: 'put',
        data: data
    })
}
