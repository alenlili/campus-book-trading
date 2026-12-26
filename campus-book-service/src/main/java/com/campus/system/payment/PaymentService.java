package com.campus.system.payment;

import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.Order;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.mapper.OrderMapper.Bill;
import com.campus.system.service.IChatMessageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.BiConsumer;

@Service
public class PaymentService {
    public static final Duration PAYMENT_WINDOW = Duration.ofMinutes(15);

    private final OrderMapper mapper;
    private final AlipaySandbox gateway;
    private final IChatMessageService messages;

    public PaymentService(OrderMapper mapper, AlipaySandbox gateway, IChatMessageService messages) {
        this.mapper = mapper;
        this.gateway = gateway;
        this.messages = messages;
    }

    public record Checkout(boolean sandbox, BigDecimal amount, int count, long remainingMs, String url) {}

    private List<Order> lockOrders(List<Long> ids, Long buyer) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)
                || new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("请选择有效订单，订单号不能重复");
        }
        // 合并付款的所有写操作均按主键顺序取锁，避免反向选择同一组订单造成死锁。
        return ids.stream().sorted().map(id -> {
            Order order = mapper.lockById(id);
            if (order == null || !order.getBuyerId().equals(buyer) || order.getPayStatus() != 0
                    || order.getOrderStatus() != 0 || order.getTotalAmount().signum() <= 0) {
                throw new IllegalStateException("订单不存在、已处理或无权付款");
            }
            return order;
        }).toList();
    }

    public long remainingMs(Order order) {
        if (order.getOrderStatus() != 0 || order.getPayStatus() != 0) return 0;
        LocalDateTime end = mapper.billExpiry(order.getId());
        if (end == null) end = order.getCreateTime().plus(PAYMENT_WINDOW);
        return Math.max(0L, Duration.between(LocalDateTime.now(), end).toMillis());
    }

    private LocalDateTime deadline(List<Order> orders) {
        var end = orders.stream().map(Order::getCreateTime).min(LocalDateTime::compareTo).orElseThrow().plus(PAYMENT_WINDOW);
        if (!end.isAfter(LocalDateTime.now())) throw new IllegalStateException("已超出付款时间");
        return end;
    }

    private BigDecimal total(List<Order> orders) {
        return orders.stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public Checkout checkout(List<Long> ids, Long buyer, boolean start) {
        List<Order> orders = lockOrders(ids, buyer);
        LocalDateTime end = deadline(orders);
        BigDecimal amount = total(orders);
        int count = orders.size();
        String url = null;
        Set<String> numbers = new HashSet<>();
        for (var order : orders) numbers.add(mapper.paymentNo(order.getId()));
        if (numbers.size() > 1) throw new IllegalStateException("存在不同的支付单，请分别付款");
        String no = numbers.iterator().next();
        if (no != null) {
            // 从任一子订单重开收银台时，仍然展示并支付原合并账单，不能生成第二张支付单。
            Bill bill = mapper.lockBill(no);
            if (!gateway.enabled() || !buyer.equals(bill.buyerId()) || bill.closed() || bill.tradeNo() != null
                    || !bill.expiresAt().isAfter(LocalDateTime.now())) {
                throw new IllegalStateException("支付单已关闭或正在核对");
            }
            amount = bill.amount();
            count = bill.orderCount();
            end = bill.expiresAt();
            if (start) url = gateway.page(bill);
        } else if (start && gateway.enabled()) {
            no = "CB" + UUID.randomUUID().toString().replace("-", "");
            Bill bill = new Bill(no, buyer, amount, count, end, null, false);
            mapper.insertBill(bill);
            for (var order : orders) {
                if (mapper.bind(order.getId(), no) != 1) throw new IllegalStateException("订单状态已变更");
            }
            url = gateway.page(bill);
        }
        return new Checkout(gateway.enabled(), amount, count, Duration.between(LocalDateTime.now(), end).toMillis(), url);
    }

    @Transactional
    public void mock(List<Long> ids, Long buyer, BiConsumer<Long, ChatMessage> push) {
        gateway.requireMock();
        var orders = lockOrders(ids, buyer);
        deadline(orders);
        for (var order : orders) {
            if (mapper.paymentNo(order.getId()) != null) throw new IllegalStateException("请使用支付宝付款");
        }
        settle(orders, push);
    }

    @Transactional
    public void accept(AlipaySandbox.Receipt receipt, BiConsumer<Long, ChatMessage> push) {
        if (!gateway.enabled() || receipt.no() == null || !receipt.no().matches("CB[0-9a-f]{32}")
                || receipt.trade() == null || !receipt.trade().matches("[0-9]{1,64}")) {
            throw new IllegalArgumentException("流水号异常");
        }
        List<Long> ids = mapper.paymentIds(receipt.no());
        Bill bill = mapper.lockBill(receipt.no());
        if (bill == null || bill.closed() || bill.amount().compareTo(receipt.amount()) != 0
                || ids.size() != bill.orderCount()) throw new IllegalStateException("支付单不匹配");
        if (receipt.trade().equals(bill.tradeNo())) return;
        if (bill.tradeNo() != null) throw new IllegalStateException("流水号冲突");
        // 通知可能晚于倒计时。已通过验签或主动查账的成功结果以平台为准。
        var orders = lockOrders(ids, bill.buyerId());
        if (total(orders).compareTo(bill.amount()) != 0 || mapper.markPaid(receipt.no(), receipt.trade()) != 1)
            throw new IllegalStateException("支付账单异常");
        settle(orders, push);
    }

    private void settle(List<Order> orders, BiConsumer<Long, ChatMessage> push) {
        for (var order : orders) {
            order.setPayStatus((byte) 1);
            order.setPayTime(LocalDateTime.now());
            if (order.getDeliveryMethod() == 2) {
                order.setOrderStatus((byte) 2);
                order.setFinishTime(order.getPayTime());
            }
            if (mapper.updateById(order) != 1) throw new IllegalStateException("订单状态更新失败");
            ChatMessage msg = new ChatMessage();
            msg.setFromUserId(0L);
            msg.setToUserId(order.getSellerId());
            msg.setContent("订单 " + order.getOrderSn() + " 已付款。");
            msg.setMsgType(1);
            msg.setIsRead((byte) 0);
            messages.save(msg);
            if (push != null) push.accept(order.getSellerId(), msg);
        }
    }

    @Transactional
    public void expire(Long id) {
        Order order = mapper.lockById(id);
        if (order != null && order.getPayStatus() == 0 && order.getOrderStatus() == 0
                && !order.getCreateTime().plus(PAYMENT_WINDOW).isAfter(LocalDateTime.now())
                && mapper.paymentNo(id) == null) cancel(order);
    }

    @Transactional
    public void closeExpired(String no) {
        List<Long> ids = mapper.paymentIds(no);
        Bill bill = mapper.lockBill(no);
        if (bill == null || bill.tradeNo() != null || bill.closed()
                || bill.expiresAt().isAfter(LocalDateTime.now()) || ids.size() != bill.orderCount()) return;
        if (mapper.closeBill(no) != 1) throw new IllegalStateException("支付单已变更");
        for (Order order : lockOrders(ids, bill.buyerId())) cancel(order);
    }

    private void cancel(Order order) {
        order.setOrderStatus((byte) 3);
        order.setCancelTime(LocalDateTime.now());
        order.setCancelType(2);
        order.setCancelReason("订单超时未支付，系统自动取消");
        if (mapper.updateById(order) != 1) throw new IllegalStateException("超时取消失败");
        mapper.restoreStock(order.getId());
    }
}
