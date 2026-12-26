package com.campus.system.entity.dto;

import com.campus.system.entity.Order;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class OrderDetailDTO extends Order {
    private String buyerAvatar;
    private String sellerAvatar;
    private String sellerType;
    private boolean singleSidedReview;
    private Boolean hasPendingAppeal;
    // 以服务端时钟为准，合并支付时取整张支付单的剩余时间。
    private long remainingMs;
}
