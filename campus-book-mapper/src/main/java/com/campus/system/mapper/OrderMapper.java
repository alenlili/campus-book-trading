package com.campus.system.mapper;

import com.campus.system.entity.Order;
import com.campus.system.entity.ChatMessage;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface OrderMapper extends BaseMapper<Order> {

    @Select("SELECT * FROM `order` WHERE id=#{id} FOR UPDATE")
    Order lockById(Long id);

    @Select("SELECT * FROM chat_message WHERE id=#{id} FOR UPDATE")
    ChatMessage lockCard(Long id);

    // 只有售罄的书随库存回补恢复在售。卖家下架和平台封锁都保持原状。
    @Update("UPDATE book b JOIN `order` o ON b.id=o.book_id SET b.stock=b.stock+o.stock_quantity, " +
            "b.status=IF(b.status=2,1,b.status) WHERE o.id=#{id} AND b.is_electronic=0")
    int restoreStock(Long id);

    @Select("SELECT p.expires_at FROM `order` o JOIN sandbox_payment p ON p.payment_no=o.payment_no WHERE o.id=#{id}")
    LocalDateTime billExpiry(Long id);

    @Select("SELECT payment_no FROM `order` WHERE id=#{id} FOR UPDATE")
    String paymentNo(Long id);

    @Select("SELECT id FROM `order` WHERE payment_no=#{no} ORDER BY id FOR UPDATE")
    List<Long> paymentIds(String no);

    @Update("UPDATE `order` SET payment_no=#{no} WHERE id=#{id} AND payment_no IS NULL AND pay_status=0 AND order_status=0")
    int bind(@Param("id") Long id, @Param("no") String no);

    record Bill(String paymentNo, Long buyerId, BigDecimal amount, int orderCount, LocalDateTime expiresAt,
                String tradeNo, boolean closed) {}

    @Insert("INSERT INTO sandbox_payment(payment_no,buyer_id,amount,order_count,expires_at) " +
            "VALUES(#{paymentNo},#{buyerId},#{amount},#{orderCount},#{expiresAt})")
    int insertBill(Bill bill);

    @Select("SELECT * FROM sandbox_payment WHERE payment_no=#{no} FOR UPDATE")
    Bill lockBill(String no);

    @Select("SELECT payment_no FROM sandbox_payment WHERE closed=0 AND trade_no IS NULL " +
            "AND expires_at<=DATE_SUB(NOW(),INTERVAL 1 MINUTE) ORDER BY expires_at LIMIT 100")
    List<String> expiredBills();

    @Update("UPDATE sandbox_payment SET trade_no=#{trade} WHERE payment_no=#{no} AND trade_no IS NULL AND closed=0")
    int markPaid(@Param("no") String no, @Param("trade") String trade);

    @Update("UPDATE sandbox_payment SET closed=1 WHERE payment_no=#{no} AND trade_no IS NULL AND closed=0")
    int closeBill(String no);
}
