package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@TableName("user")
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 登录账号(学号/手机号)
     */
    @TableField("username")
    private String username;

    /**
     * 登录密码的加盐哈希，仅用于服务端校验
     */
    @TableField("password")
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude
    private String password;

    /**
     * 用户昵称
     */
    @TableField("nickname")
    private String nickname;

    /**
     * 头像URL
     */
    @TableField("avatar")
    private String avatar;

    /**
     * 用户类型: 0-学生, 1-从业者, 2-管理员
     */
    @TableField("user_type")
    private Byte userType;

    /**
     * 认证状态: 0-未认证, 1-认证中, 2-已认证
     */
    @TableField("auth_status")
    private Byte authStatus;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private LocalDateTime updateTime;

    /**
     * 绑定的手机号
     */
    @TableField("phone")
    private String phone;

    /**
     * 学校名称
     */
    @TableField("school")
    private String school;

    @TableField("campus")
    private String campus;

    /**
     * 学号
     */
    @TableField("student_id")
    private String studentId;
    /**
     * 个人简介/签名
     */
    @TableField("bio")
    private String bio;

    private Integer fansCount;

    private Integer followingCount;

    /**
     * 学生认证: 0-未认证, 1-认证中, 2-已认证
     */
    @TableField("student_auth_status")
    private Integer studentAuthStatus;

    /**
     * 卖家综合星级 (冗余字段，避免全表扫评价表)
     */
    private java.math.BigDecimal sellerRating;

    /**
     * 买家综合星级 (冗余字段)
     */
    private java.math.BigDecimal buyerRating;

    /**
     * 参与评价的总单数 (通常以卖家身份被评的单数为主，用于计算平均值权重)
     */
    private Integer reviewCount;

    /**
     * 账号状态: 0-正常, 1-已封禁
     */
    private Integer status;

    private Integer gender;

    @TableField(exist = false)
    private Boolean hasPendingOfficialApply; // 是否有正在审核的一手申请

    /**
     * 商家物流综合评分
     */
    private java.math.BigDecimal logisticsRating;

}
