package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.util.List;

@Data
@TableName("comment")
public class Comment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer targetType;
    private Long targetId;
    private Long userId;
    private String content;

    // 默认0为主楼
    private Long parentId;

    // 目标用户ID (回复具体某个人)
    private Long replyToUserId;

    // 展示用字段，不写入评论表。
    @TableField(exist = false)
    private String authorName;
    @TableField(exist = false)
    private String authorAvatar;

    // 被回复人昵称 (@某人)
    @TableField(exist = false)
    private String replyToUserName;

    // 子评论列表 (楼中楼挂载点)
    @TableField(exist = false)
    private List<Comment> children;

    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private java.time.LocalDateTime createTime;

    @TableField(exist = false)
    private Integer userStatus; // 记录留言者的账号状态 (0正常，1封禁)

    private Integer status; // 0-正常, 1-违规屏蔽

    /**
     * 社交关系状态（用于前端判断是否被拉黑折叠）
     * 0: 正常, 3: 被拉黑/拉黑
     * 查询时填充，不参与持久化。
     */
    @TableField(exist = false)
    private Integer relationStatus;

    private String images;      // 评论附图
    private Integer likeCount;
    private Integer dislikeCount;

    @TableField(exist = false)
    private Boolean isLiked; // 当前用户是否点过赞

    @TableField(exist = false)
    private Boolean isDisliked;
}
