package com.campus.system.task;

import com.campus.system.mapper.OrderReviewMapper;
import com.campus.system.service.IOrderReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReviewPublicationTask {
    private final OrderReviewMapper mapper;
    private final IOrderReviewService reviews;

    @Scheduled(fixedDelay = 60_000)
    public void publishDueReviews() {
        // 每条评价单独提交，某一笔失败不影响其余订单。
        for (var review : mapper.dueReviews()) {
            try {
                reviews.publishExpiredReview(review.getId(), review.getOrderId());
            } catch (RuntimeException ex) {
                log.warn("评价 {} 到期公开失败，下次重试", review.getId(), ex);
            }
        }
    }
}
