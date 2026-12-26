package com.campus.system.service;

import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.Order;
import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.dto.OrderDetailDTO;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

public interface IOrderService extends IService<Order> {
    Long createOrder(Order orderRequest, Long buyerId, BiConsumer<Long, ChatMessage> wsPusher);

    List<Long> batchCreateOrder(Map<String, Object> payload, Long currentUserId);

    /** 仅用于模拟付款。沙箱订单由支付通知或查账结果确认。 */
    void mockPayOrders(List<Long> orderIds, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher);

    List<Order> getOrderList(String role, Long userId);

    void hideOrder(Long id, Long currentUserId);

    OrderDetailDTO getOrderDetail(Long orderId, Long currentUserId);

    void deliverOrder(Long id, Map<String, String> params, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher);

    void receiveOrder(Long id, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher);

    void cancelOrder(Long id, Map<String, String> params, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher);

    List<Order> getActiveChatOrders(Long targetUserId, Long currentUserId);

    List<Map<String, Object>> getPendingReviewOrders(Long userId);

    /** 模拟付款时可单独补交运费，金额以该订单绑定的运费卡为准。 */
    void payFreight(Map<String, Object> params, Long buyerId, BiConsumer<Long, ChatMessage> wsPusher);

    List<Map<String, Object>> getEbookLibrary(Long userId);
}
