package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("order_review")
public class OrderReview {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private Long bookId;
    private Long reviewerId;
    private Long targetId;
    private Integer evaluateRole; // 1-买家评卖家, 2-卖家评买家

    private Integer status; // 0-正常, 1-违规屏蔽

    private BigDecimal score;
    private BigDecimal logisticsScore;

    private String content;
    private String images;
    private String appendContent;

    // 追评和审核可能读到公开前的旧数据，普通更新不得把评价改回隐藏。
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer isBlind; // 1-隐藏中, 0-已公开

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime appendTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime imagesUpdateTime;

}
