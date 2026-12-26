package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("favorite")
public class Favorite {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long bookId;

    @TableField("folder_name")
    private String folderName;

    private LocalDateTime createTime;

    // 商品、卖家及交付信息以查询时的数据为准。

    @TableField(exist = false)
    private String bookTitle;

    @TableField(exist = false)
    private String coverImage;

    @TableField(exist = false)
    private BigDecimal price;

    @TableField(exist = false)
    private Byte status;

    @TableField(exist = false)
    private Integer stock;

    @TableField("quantity")
    private Integer quantity;

    @TableField(exist = false)
    private BigDecimal originalPrice;

    @TableField(exist = false)
    private String sellerType;

    @TableField(exist = false)
    private Integer isElectronic;

    @TableField(exist = false)
    private Integer deliverySupport;

    @TableField(exist = false)
    private Integer shippingType;

    @TableField(exist = false)
    private BigDecimal freightFee;

    @TableField(exist = false)
    private String sellerCity;

    @TableField(exist = false)
    private String sellerDistrict;

    @TableField(exist = false)
    private String sellerProvince;

    /**
     * 卖家账号状态 (0-正常, 1-封禁)
     * exist = false 表示这个字段不在数据库的 favorite 表里
     */
    @TableField(exist = false)
    private Integer sellerStatus;

    /**
     * 当前用户与卖家的社交关系 (3-我拉黑他, 4-他拉黑我)
     * exist = false 表示这个字段不在数据库的 favorite 表里
     */
    @TableField(exist = false)
    private Integer relationStatus;
}
