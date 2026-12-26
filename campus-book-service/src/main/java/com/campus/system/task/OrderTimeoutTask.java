package com.campus.system.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.system.entity.Order;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.payment.AlipaySandbox;
import com.campus.system.payment.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderTimeoutTask {
    private final OrderMapper mapper;
    private final PaymentService payments;
    private final AlipaySandbox gateway;

    @Scheduled(cron = "0 * * * * ?")
    public void cancelTimeoutOrders() {
        var pending = mapper.selectList(new QueryWrapper<Order>().select("id")
                .eq("order_status", 0).eq("pay_status", 0).isNull("payment_no")
                .le("create_time", LocalDateTime.now().minus(PaymentService.PAYMENT_WINDOW)).last("LIMIT 500"));
        for (Order order : pending) {
            try {
                payments.expire(order.getId());
            } catch (RuntimeException ex) {
                log.warn("订单 {} 超时处理失败，等待重试", order.getId());
            }
        }
        if (!gateway.enabled()) return;
        // 查账期间不持有数据库锁。通知同时到达时，由事务内的流水号和状态决定是否已处理。
        for (String no : mapper.expiredBills()) {
            try {
                var receipt = gateway.reconcile(no);
                if (receipt == null) payments.closeExpired(no);
                else payments.accept(receipt, null);
            } catch (Exception ex) {
                log.warn("沙箱支付单 {} 暂未核实，保留库存并重试", no);
            }
        }
    }
}
