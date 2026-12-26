package com.campus.system.service.impl.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.system.entity.Book;
import com.campus.system.entity.Order;
import com.campus.system.entity.User;
import com.campus.system.entity.UserAddress;
import com.campus.system.mapper.BookMapper;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.mapper.UserAddressMapper;
import com.campus.system.mapper.UserMapper;
import com.campus.system.service.admin.IAdminDashboardService;
import com.campus.system.service.cache.RedisCacheKeys;
import com.campus.system.service.cache.RedisCacheService;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminDashboardServiceImpl implements IAdminDashboardService {
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private UserAddressMapper userAddressMapper;

    @Autowired
    private RedisCacheService redisCacheService;

    @Override
    public Map<String, Object> getDashboardStats() {
        return redisCacheService.getOrLoad(
                RedisCacheKeys.ADMIN_DASHBOARD,
                new TypeReference<Map<String, Object>>() {
                },
                Duration.ofSeconds(60),
                this::loadDashboardStats
        );
    }

    private Map<String, Object> loadDashboardStats() {
        Map<String, Object> data = new HashMap<>();

        data.put("totalUsers", userMapper.selectCount(null));
        data.put("totalBooks", bookMapper.selectCount(null));
        data.put("totalOrders", orderMapper.selectCount(null));

        QueryWrapper<Order> revenueQw = new QueryWrapper<>();
        revenueQw.eq("pay_status", 1).select("IFNULL(SUM(total_amount), 0) as revenue");
        List<Map<String, Object>> revenueList = orderMapper.selectMaps(revenueQw);
        data.put("totalRevenue", revenueList != null && !revenueList.isEmpty() ? revenueList.get(0).get("revenue") : 0);

        List<Map<String, Object>> genderRaw = userMapper.selectMaps(
                new QueryWrapper<User>().select("gender, COUNT(id) as value").groupBy("gender")
        );
        List<Map<String, Object>> genderList = new ArrayList<>();
        for (Map<String, Object> map : genderRaw) {
            Integer gender = (Integer) map.get("gender");
            String name = gender != null && gender == 1 ? "男性" : (gender != null && gender == 2 ? "女性" : "保密");
            Map<String, Object> item = new HashMap<>();
            item.put("name", name);
            item.put("value", map.get("value"));
            genderList.add(item);
        }
        data.put("genderData", genderList);

        long electronicCount = bookMapper.selectCount(new QueryWrapper<Book>().eq("is_electronic", 1));
        long physicalCount = bookMapper.selectCount(new QueryWrapper<Book>().eq("is_electronic", 0));
        List<Map<String, Object>> bookTypeList = new ArrayList<>();
        bookTypeList.add(Map.of("name", "数字资料", "value", electronicCount));
        bookTypeList.add(Map.of("name", "实体书籍", "value", physicalCount));
        data.put("bookTypeData", bookTypeList);

        List<String> dateCategories = new ArrayList<>();
        List<Long> orderCounts = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");

        // 一次查齐最近七天，再补齐没有交易的日期。时间范围查询保留索引可用性。
        QueryWrapper<Order> trend = new QueryWrapper<Order>()
                .ge("create_time",today.minusDays(6).atStartOfDay())
                .lt("create_time",today.plusDays(1).atStartOfDay())
                .select("DATE(create_time) AS day_key, COUNT(*) AS amount")
                .groupBy("DATE(create_time)");
        Map<String, Number> totals = new HashMap<>();
        for (Map<String,Object> row : orderMapper.selectMaps(trend)) {
            totals.put(row.get("day_key").toString(), (Number) row.get("amount"));
        }
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            dateCategories.add(day.format(formatter));
            orderCounts.add(totals.getOrDefault(day.toString(),0).longValue());
        }

        List<Map<String, Object>> schoolRaw = userMapper.selectMaps(
                new QueryWrapper<User>().select("school, COUNT(id) as value")
                        .groupBy("school")
                        .orderByDesc("value")
                        .last("LIMIT 5")
        );
        data.put("schoolData", schoolRaw);

        List<Map<String, Object>> provinceRaw = userAddressMapper.selectMaps(
                new QueryWrapper<UserAddress>()
                        .select("province as name, COUNT(user_id) as value")
                        .eq("is_default", 1)
                        .isNotNull("province")
                        .groupBy("province")
        );
        data.put("provinceData", provinceRaw);

        Map<String, Object> trendData = new HashMap<>();
        trendData.put("categories", dateCategories);
        trendData.put("series", orderCounts);
        data.put("trendData", trendData);

        return data;
    }
}
