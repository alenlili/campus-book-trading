package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.dto.ReviewSubmitDTO;
import com.campus.system.entity.OrderReview;

import java.util.Map;

public interface IOrderReviewService extends IService<OrderReview> {

    void submitReview(Long userId, ReviewSubmitDTO dto);

    void publishExpiredReview(Long reviewId, Long orderId);

    void appendReview(Long userId, Map<String, Object> params);

    /**
     * 双向获取
     */
    Map<String, Object> getUserReviewList(Long targetUserId, String queryType, Long currentUserId, Integer pageNum, Integer pageSize);

    /**
     * 书籍详情页评价拉取
     */
    Map<String, Object> getBookReviewList(Long bookId, String filterType, Integer pageNum, Integer pageSize);

    Map<String, Object> getBookReviewStats(Long bookId);
}
