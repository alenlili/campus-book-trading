package com.campus.system.service.impl.seller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.Book;
import com.campus.system.entity.Order;
import com.campus.system.entity.SystemFeedback;
import com.campus.system.entity.User;
import com.campus.system.mapper.BookMapper;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.mapper.SystemFeedbackMapper;
import com.campus.system.mapper.UserMapper;
import com.campus.system.service.seller.ISellerOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商家订单查询
 */
@Service
public class SellerOrderServiceImpl implements ISellerOrderService {
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private BookMapper bookMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private SystemFeedbackMapper feedbackMapper;

    @Override
    public Map<String, Object> getMyOrderList(String orderSn, Integer orderStatus, Integer pageNum, Integer pageSize, Long currentSellerId) {
        Page<Order> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Order> qw = new QueryWrapper<>();

        // 仅查询当前卖家未隐藏的销售订单
        qw.eq("seller_id", currentSellerId).eq("seller_hidden", 0);

        if (orderSn != null && !orderSn.trim().isEmpty()) {
            qw.like("order_sn", orderSn);
        }
        if (orderStatus != null) {
            qw.eq("order_status", orderStatus);
        }

        qw.orderByDesc("create_time");
        orderMapper.selectPage(page, qw);

        // 列表同时展示买家、书籍及申诉状态
        List<Map<String, Object>> resultList = new ArrayList<>();
        for (Order order : page.getRecords()) {
            Map<String, Object> map = new HashMap<>();

            map.put("id", order.getId());
            map.put("orderSn", order.getOrderSn());
            map.put("totalAmount", order.getTotalAmount());
            map.put("freightFee", order.getFreightFee());
            map.put("payStatus", order.getPayStatus());
            map.put("orderStatus", order.getOrderStatus());
            map.put("deliveryMethod", order.getDeliveryMethod());
            map.put("createTime", order.getCreateTime());
            map.put("address", order.getAddress());
            map.put("remark", order.getRemark());

            // 书籍资料
            Book book = bookMapper.selectById(order.getBookId());
            if (book != null) {
                map.put("bookTitle", book.getTitle());
                map.put("coverImage", book.getCoverImage());
            }

            // 买家资料
            User buyer = userMapper.selectById(order.getBuyerId());
            if (buyer != null) {
                map.put("buyerNickname", buyer.getNickname());
                map.put("buyerAvatar", buyer.getAvatar());
            }

            // 检查是否有待处理的订单申诉（type=2，status=0）
            long pendingAppealCount = feedbackMapper.selectCount(new QueryWrapper<SystemFeedback>()
                    .eq("type", 2)
                    .eq("target_id", order.getId())
                    .eq("status", 0));
            map.put("hasPendingAppeal", pendingAppealCount > 0);

            resultList.add(map);
        }

        Map<String, Object> resData = new HashMap<>();
        resData.put("records", resultList);
        resData.put("total", page.getTotal());

        return resData;
    }
}
