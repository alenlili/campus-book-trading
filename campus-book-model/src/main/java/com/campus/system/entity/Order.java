package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.campus.system.entity.vo.ReviewVO;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@TableName("`order`")
public class Order implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("order_sn")
    private String orderSn;

    @TableField("buyer_id")
    private Long buyerId;

    @TableField("seller_id")
    private Long sellerId;

    @TableField("book_id")
    private Long bookId;

    // 下单时确定，取消和过期时按这个数量归还库存。
    @TableField("stock_quantity")
    private Integer stockQuantity;

    @TableField("total_amount")
    private BigDecimal totalAmount;

    /**
     * 交货方式: 0-快递, 1-面交, 2-电子交付
     */
    @TableField("delivery_method")
    private Byte deliveryMethod;

    /**
     * 买家留言
     */
    @TableField("remark")
    private String remark;

    /**
     * 支付状态: 0-未支付, 1-已支付
     */
    @TableField("pay_status")
    private Byte payStatus;

    /**
     * 订单状态: 0-待发货, 1-待收货, 2-已完成, 3-已取消
     */
    @TableField("order_status")
    private Byte orderStatus;

    @TableField("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 冗余展示字段：书籍名称 (数据库中不存在该字段)
     */
    @TableField(exist = false)
    private String bookTitle;

    /**
     * 冗余展示字段：书籍封面 (数据库中不存在该字段)
     */
    @TableField(exist = false)
    private String coverImage;

    // 只有快递订单保存收货地址。
    private String address;

    @TableField("original_amount")
    private BigDecimal originalAmount;

    @TableField("coupon_amount")
    private BigDecimal couponAmount;

    @TableField("tracking_number")//快递订单号
    private String trackingNumber;

    /**
     * 买家端隐藏: 0-可见, 1-隐藏
     */
    @TableField("buyer_hidden")
    private Integer buyerHidden;

    /**
     * 卖家端隐藏: 0-可见, 1-隐藏
     */
    @TableField("seller_hidden")
    private Integer sellerHidden;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime payTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime sendTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime finishTime;

    @TableField(exist = false)
    private Boolean hasReviewed; // 当前登录用户是否已经对该订单做出了评价
    @TableField(exist = false)
    private ReviewVO myReview;

    // 使用特价卡时提交的消息编号，不作为付款凭证。
    @TableField(exist = false)
    private Long extMsgId;

    // 实际支付的运费金额
    private BigDecimal freightFee;

    // 运费状态: 0-已结清/包邮, 1-运费待谈/待补交
    private Integer freightStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime cancelTime;
    private Integer cancelType;
    private String cancelReason;

    @TableField(exist = false)
    private String buyerNickname;

    @TableField(exist = false)
    private String sellerNickname;

}
