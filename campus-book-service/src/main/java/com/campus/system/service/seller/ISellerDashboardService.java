package com.campus.system.service.seller;

import java.util.Map;

/**
 * 商家数据分析盘服务接口
 */
public interface ISellerDashboardService {

    /**
     * 获取商家工作台聚合统计数据
     */
    Map<String, Object> getSellerStats(Long currentSellerId);
}
