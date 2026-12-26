package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.system.entity.OrderReview;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface OrderReviewMapper extends BaseMapper<OrderReview> {
    // create_time 由 MySQL 写入，期限也用同一数据库的时间计算。
    String DUE = "is_blind=1 AND status=0 AND create_time <= DATE_SUB(NOW(), INTERVAL 7 DAY)";

    @Select("SELECT id, order_id FROM order_review WHERE " + DUE +
            " AND EXISTS (SELECT 1 FROM `order` o WHERE o.id=order_review.order_id AND o.order_status=2)" +
            " ORDER BY create_time, id LIMIT 200")
    List<OrderReview> dueReviews();

    @Update("UPDATE order_review SET is_blind=0 WHERE id=#{id} AND order_id=#{orderId} AND " + DUE)
    int publishIfDue(@Param("id") Long id, @Param("orderId") Long orderId);

    @Update("UPDATE order_review SET is_blind=0 WHERE id=#{id} AND is_blind=1 AND status=0")
    int publishOnReply(Long id);
}
