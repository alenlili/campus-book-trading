package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("community_relation")
public class CommunityRelation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;        // 操作者ID
    private Integer targetType; // 1-评论, 2-动态
    private Long targetId;      // comment_id 或 post_id
    private Integer relationType;// 1-收藏动态, 3-点赞, 4-点踩
    private Long operatorId;    // 保留字段

    @TableField("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
