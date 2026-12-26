package com.campus.system.entity.dto;

import lombok.Data;

/**
 * 用户公开信息简略版 DTO
 * 用于粉丝列表、关注列表展示，防止敏感数据(密码、余额、手机号)泄露
 */
@Data
public class UserSimpleDTO {
    private Long id;
    private String nickname;
    private String avatar;
    private String bio; // 个性签名
    private Integer gender;
}