import request from '@/utils/request'

export function getAddressList() {
    return request({ url: '/system/address/list', method: 'get' })
}

export function addAddress(data) {
    return request({ url: '/system/address/add', method: 'post', data })
}

export function updateAddress(data) {
    return request({ url: '/system/address/update', method: 'put', data })
}

export function deleteAddress(id) {
    return request({ url: `/system/address/${id}`, method: 'delete' })
}

export function setDefaultAddress(id) {
    return request({ url: `/system/address/setDefault/${id}`, method: 'put' })
}

// 获取卖家的默认发货地 (仅返回省市区，保护隐私)
export function getSellerLocation(sellerId) {
    return request({
        url: `/system/address/sellerLocation/${sellerId}`,
        method: 'get'
    })
}
