package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user_relation")
public class UserRelation {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long followerId;  // 发起方 ID
    private Long targetId;    // 目标方 ID

    /**
     * 1-关注, 2-拉黑
     */
    private Integer relationType;

    private LocalDateTime createTime;
}