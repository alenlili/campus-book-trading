package com.campus.system.service.seller;

import java.util.Map;

/**
 * 商家经营后台 - 发货与履约中心服务接口
 */
public interface ISellerOrderService {

    /**
     * 按商家分页查询订单及商品摘要
     */
    Map<String, Object> getMyOrderList(String orderSn, Integer orderStatus, Integer pageNum, Integer pageSize, Long currentSellerId);
}
