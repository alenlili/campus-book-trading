package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user_address")
public class UserAddress {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private String receiverName; // 收件人姓名
    private String phone;        // 联系电话
    private String province;     // 省
    private String city;         // 市
    private String district;     // 区/县
    private String detailAddress;// 详细地址
    private Integer isDefault;   // 0-非默认, 1-默认

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}