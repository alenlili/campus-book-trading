package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@TableName("book")
public class Book implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 发布者ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 分类ID
     */
    @TableField("category_id")
    private Integer categoryId;

    /**
     * 书名
     */
    @TableField("title")
    private String title;

    /**
     * 作者
     */
    @TableField("author")
    private String author;

    /**
     * ISBN编号
     */
    @TableField("isbn")
    private String isbn;

    /**
     * 售价
     */
    @TableField("price")
    private BigDecimal price;

    /**
     * 原价
     */
    @TableField("original_price")
    private BigDecimal originalPrice;

    /**
     * 书籍状态描述(新旧、笔记等)
     */
    @TableField("description")
    private String description;

    /**
     * 封面图
     */
    @TableField("cover_image")
    private String coverImage;

    /**
     * 是否为电子书: 0-实体, 1-电子
     */
    @TableField("is_electronic")
    private Byte isElectronic;

    /**
     * 库存
     */
    @TableField("stock")
    private Integer stock;

    // 编辑时记录打开表单那一刻的库存，避免覆盖期间发生的交易。
    @TableField(exist = false)
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    private Integer originalStock;

    /**
     * 状态: 1-在售, 0-下架, 2-已售罄
     */
    @TableField("status")
    private Byte status;

    @TableField("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String sellerNickname;

    @TableField(exist = false)
    private String sellerAvatar;

    @TableField(exist = false)
    private String sellerSchool;

    @TableField(exist = false)
    private String sellerCampus;

    @TableField(exist = false)
    private String sellerBio;

    @TableField(exist = false)
    private String sellerCity;

    /**
     * 浏览量
     */
    @TableField("view_count")
    private Integer viewCount;

    /**
     * 想要/收藏数
     */
    @TableField("want_count")
    private Integer wantCount;

    /**
     * 书籍内页实拍多图
     */
    @TableField("detail_images")
    private String detailImages;

    /**
     * 动态前置接口数据：卖家好评率 (数据库中不存在该字段)
     */
    @TableField(exist = false)
    private String sellerReputation;

    /**
     * 动态前置接口数据：卖家发货速度/履约率 (数据库中不存在该字段)
     */
    @TableField(exist = false)
    private String deliverySpeed;

    /**
     * 电子书源文件或下载链接
     */
    @TableField("file_url")
    private String fileUrl;

    /**
     * 卖家类型: c2c-个人闲置, official-一手认证商家
     */
    @TableField("seller_type")
    private String sellerType;

    @TableField("delivery_support")
    private Integer deliverySupport;

    /**
     * 逻辑删除: 0-正常, 1-已删除(管理员可见)
     */
    @TableField("is_deleted")
    private Integer isDeleted;

    @TableField(exist = false)
    private java.math.BigDecimal sellerRating;
    @TableField(exist = false)
    private java.math.BigDecimal buyerRating;
    @TableField(exist = false)
    private Integer fansCount;
    @TableField(exist = false)
    private Integer reviewCount;

    // 运费类型: 0-包邮, 1-固定运费, 2-待谈
    private Integer shippingType;

    // 运费金额
    private java.math.BigDecimal freightFee;

    /**
     * 卖家账号状态 (用于前端拦截封禁用户的商品)
     * 并非 book 表真实字段
     */
    @TableField(exist = false)
    private Integer sellerStatus;

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String sellerName;

}
