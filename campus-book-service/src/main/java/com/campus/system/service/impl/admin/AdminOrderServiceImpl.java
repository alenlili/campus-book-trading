package com.campus.system.service.impl.admin;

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
import com.campus.system.service.admin.IAdminOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 订单管理与交易仲裁
 */
@Service
public class AdminOrderServiceImpl implements IAdminOrderService {
    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SystemFeedbackMapper feedbackMapper;

    @Override
    public Page<Order> getOrderList(String orderSn, Integer orderStatus, Integer pageNum, Integer pageSize) {
        Page<Order> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Order> qw = new QueryWrapper<>();

        if (orderSn != null && !orderSn.trim().isEmpty()) {
            qw.eq("order_sn", orderSn);
        }
        if (orderStatus != null) qw.eq("order_status", orderStatus);

        qw.orderByDesc("create_time");
        orderMapper.selectPage(page, qw);

        // 一页只查一次商品和一次用户资料，买卖双方可能出现在多笔订单中。
        if (page.getRecords().isEmpty()) return page;
        var bookIds = page.getRecords().stream().map(Order::getBookId).distinct().toList();
        var userIds = page.getRecords().stream()
                .flatMap(order -> java.util.stream.Stream.of(order.getBuyerId(), order.getSellerId())).distinct().toList();
        var books = bookMapper.selectList(new QueryWrapper<Book>().select("id", "title").in("id", bookIds))
                .stream().collect(java.util.stream.Collectors.toMap(Book::getId, book -> book));
        var users = userMapper.selectList(new QueryWrapper<User>().select("id", "nickname").in("id", userIds))
                .stream().collect(java.util.stream.Collectors.toMap(User::getId, user -> user));
        for (Order order : page.getRecords()) {
            Book book = books.get(order.getBookId());
            order.setBookTitle(book == null ? "书籍已失效" : book.getTitle());
            User buyer = users.get(order.getBuyerId());
            User seller = users.get(order.getSellerId());
            order.setBuyerNickname(buyer == null ? "未知用户" : buyer.getNickname());
            order.setSellerNickname(seller == null ? "未知用户" : seller.getNickname());
        }

        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void forceCancel(Long id, Map<String, String> params) {
        Order order = orderMapper.lockById(id);
        if (order == null) throw new IllegalArgumentException("订单不存在");
        if (order.getOrderStatus() != 0 || order.getPayStatus() != 0 || orderMapper.paymentNo(id) != null) {
            throw new IllegalStateException("仅可取消未付款且没有进行中支付的待处理订单");
        }
        String reason = params == null ? null : params.get("reason");
        order.setOrderStatus((byte) 3);
        order.setCancelTime(LocalDateTime.now());
        order.setCancelType(2);
        order.setCancelReason(reason == null ? "管理员根据平台规则终止交易" : reason);
        orderMapper.updateById(order);
        orderMapper.restoreStock(id);
    }

    @Override
    public Map<String, Object> getOrderDetail(Long id) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }

        Map<String, Object> detail = new HashMap<>();
        detail.put("order", order);

        // 书籍信息
        Book book = bookMapper.selectById(order.getBookId());
        if (book != null) book.setFileUrl(null);
        detail.put("book", book);

        // 交易双方资料
        User buyer = participant(order.getBuyerId());
        User seller = participant(order.getSellerId());
        detail.put("buyer", buyer);
        detail.put("seller", seller);

        // 查询是否有待处理的订单申诉（type=2）
        long feedbackCount = feedbackMapper.selectCount(new QueryWrapper<SystemFeedback>()
                .eq("target_id", order.getId())
                .eq("type", 2));
        detail.put("hasAppeal", feedbackCount > 0);

        return detail;
    }

    private User participant(Long id) {
        return userMapper.selectOne(new QueryWrapper<User>().select("id", "nickname", "phone").eq("id", id));
    }
}
