package com.campus.system.service.admin;

import java.util.Map;

/**
 * 平台看板统计
 */
public interface IAdminDashboardService {

    /**
     * 一次性输出全盘聚合数据
     */
    Map<String, Object> getDashboardStats();
}
