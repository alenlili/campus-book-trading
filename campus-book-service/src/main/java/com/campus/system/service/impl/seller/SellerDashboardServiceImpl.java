package com.campus.system.service.impl.seller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.system.entity.Book;
import com.campus.system.entity.Order;
import com.campus.system.mapper.BookMapper;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.service.cache.RedisCacheKeys;
import com.campus.system.service.cache.RedisCacheService;
import com.campus.system.service.seller.ISellerDashboardService;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SellerDashboardServiceImpl implements ISellerDashboardService {
    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private RedisCacheService redisCacheService;

    @Override
    public Map<String, Object> getSellerStats(Long currentSellerId) {
        return redisCacheService.getOrLoad(
                RedisCacheKeys.sellerDashboard(currentSellerId),
                new TypeReference<Map<String, Object>>() {
                },
                Duration.ofSeconds(60),
                () -> loadSellerStats(currentSellerId)
        );
    }

    private Map<String, Object> loadSellerStats(Long currentSellerId) {
        Map<String, Object> data = new HashMap<>();

        long onlineBooks = bookMapper.selectCount(new QueryWrapper<Book>()
                .eq("user_id", currentSellerId).eq("status", 1).eq("is_deleted", 0));
        long offlineBooks = bookMapper.selectCount(new QueryWrapper<Book>()
                .eq("user_id", currentSellerId).in("status", Arrays.asList(0, 2)).eq("is_deleted", 0));
        data.put("onlineBooks", onlineBooks);
        data.put("offlineBooks", offlineBooks);

        long pendingShipOrders = orderMapper.selectCount(new QueryWrapper<Order>()
                .eq("seller_id", currentSellerId).eq("order_status", 0).eq("pay_status", 1));
        long completedOrders = orderMapper.selectCount(new QueryWrapper<Order>()
                .eq("seller_id", currentSellerId).eq("order_status", 2));
        data.put("pendingShipOrders", pendingShipOrders);
        data.put("completedOrders", completedOrders);

        QueryWrapper<Order> revenueQw = new QueryWrapper<>();
        revenueQw.eq("seller_id", currentSellerId)
                .eq("pay_status", 1)
                .select("IFNULL(SUM(total_amount), 0) as revenue");
        List<Map<String, Object>> revenueList = orderMapper.selectMaps(revenueQw);
        data.put("totalRevenue", revenueList != null && !revenueList.isEmpty() ? revenueList.get(0).get("revenue") : 0);

        List<String> dateCategories = new ArrayList<>();
        List<Double> revenueSeries = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");

        // 一次查齐最近七天，再补齐没有交易的日期。时间范围查询保留索引可用性。
        QueryWrapper<Order> trend = new QueryWrapper<Order>()
                .ge("create_time",today.minusDays(6).atStartOfDay())
                .lt("create_time",today.plusDays(1).atStartOfDay())
                .eq("seller_id",currentSellerId).eq("pay_status",1)
                .select("DATE(create_time) AS day_key, SUM(total_amount) AS amount")
                .groupBy("DATE(create_time)");
        Map<String, Number> totals = new HashMap<>();
        for (Map<String,Object> row : orderMapper.selectMaps(trend)) {
            totals.put(row.get("day_key").toString(), (Number) row.get("amount"));
        }
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            dateCategories.add(day.format(formatter));
            revenueSeries.add(totals.getOrDefault(day.toString(),0).doubleValue());
        }

        Map<String, Object> trendData = new HashMap<>();
        trendData.put("categories", dateCategories);
        trendData.put("series", revenueSeries);
        data.put("trendData", trendData);

        return data;
    }
}
