import request from '@/utils/request'

// 绑定/换绑手机号
export function bindPhoneApi(data) {
    return request({ url: '/system/user/account/phone/bind', method: 'post', data })
}

// 注销(解绑)手机号
export function unbindPhoneApi() {
    return request({ url: '/system/user/account/phone/unbind', method: 'post' })
}

// 提交/更新学校认证
export function authSchoolApi(data) {
    return request({ url: '/system/user/account/school/auth', method: 'post', data })
}

// 若未绑定手机号，解绑学校时需同时提供手机号和当前密码。
export function unbindSchoolApi(data) {
    return request({ url: '/system/user/account/school/unbind', method: 'post', data })
}
