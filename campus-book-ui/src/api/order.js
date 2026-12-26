import request from '@/utils/request'

// 单件提交创建新订单 (内置快捷私信逻辑)
export function createOrder(data) {
    return request({
        url: '/system/order/create',
        method: 'post',
        data: data
    })
}

// 购物车批量结算拆单 (拆分面交/快递/虚拟订单)
export function batchCreateOrder(data) {
    return request({
        url: '/system/order/batchCreate',
        method: 'post',
        data
    })
}

// 个人主页和聊天侧栏分别传入角色名和查询对象。
export function getOrderList(paramsOrRole) {
    const finalParams = typeof paramsOrRole === 'string'
        ? { role: paramsOrRole }
        : paramsOrRole;

    return request({
        url: '/system/order/list',
        method: 'get',
        params: finalParams
    })
}

// 获取单笔订单详情
export function getOrderDetail(id) {
    return request({
        url: `/system/order/detail/${id}`,
        method: 'get'
    })
}

// 卖家发货 (带单号)
export function deliverOrder(id, trackingNumber) {
    return request({
        url: `/system/order/deliver/${id}`,
        method: 'put',
        data: { trackingNumber }
    })
}

// 买家确认收货后，订单进入已完成状态，可以提交评价。
export function receiveOrder(id) {
    return request({
        url: `/system/order/receive/${id}`,
        method: 'put'
    })
}

// 取消未付款订单时按购买数量回补库存。
export function cancelOrder(id, reason) {
    return request({
        url: `/system/order/cancel/${id}`,
        method: 'put',
        data: { reason: reason }
    })
}

// 模拟支付仅在 mock 模式下可用。
export function payOrders(orderIds) {
    const idsArray = Array.isArray(orderIds) ? orderIds : [orderIds];

    return request({
        url: '/system/order/mockPay',
        method: 'post',
        data: { orderIds: idsArray }
    })
}


// 只传订单编号，合计金额与剩余时间由服务端返回。
export const checkout = (orderIds, start = false) =>
    request.post('/system/order/checkout', { orderIds }, { params: { start } })

export const paymentMode = () => request.get('/system/order/paymentMode')

export const payFreight = (orderId, extMsgId) =>
    request.post('/system/order/payFreight', { orderId, extMsgId })
