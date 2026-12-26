package com.campus.system.entity.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ReviewVO {
    private Long id;

    // 基础评价信息
    private Integer evaluateRole; // 1-买家评价, 2-卖家评价
    private BigDecimal score;     // 综合星级
    private String content;       // 评价文字
    private String images;        // 逗号拼接的图片

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createTime; // 评价时间

    // 评价人公开资料。
    private Long reviewerId;
    private String reviewerNickname;
    private String reviewerAvatar;

    // 评价对应的商品信息。
    private Long bookId;
    private String bookTitle;
    private String bookCover; // 商品快照封面
    private Long orderId;           // 用于跳转订单详情
    private Long targetId;          // 被评价人ID
    private String targetNickname;  // 被评价人昵称
    private String targetAvatar;    // 被评价人头像

    private String appendContent; // 追评文字内容

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime appendTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime imagesUpdateTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime finishTime;

    // 双盲状态：1-隐藏中(仅自己可见), 0-已公开
    private Integer isBlind;
    private String orderSn;

    private java.math.BigDecimal logisticsScore; // 物流星级 (选填)
}
