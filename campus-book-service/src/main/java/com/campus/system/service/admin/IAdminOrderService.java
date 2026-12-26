package com.campus.system.service.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.Order;

import java.util.Map;

/**
 * 后台管理端 - 订单与交易仲裁服务接口
 */
public interface IAdminOrderService {

    Page<Order> getOrderList(String orderSn, Integer orderStatus, Integer pageNum, Integer pageSize);

    void forceCancel(Long id, Map<String, String> params);

    Map<String, Object> getOrderDetail(Long id);
}