package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("post")
public class Post {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long communityId;   // 所属社区ID
    private Long userId;        // 发帖人ID
    private String title;       // 标题
    private String content;     // 内容(富文本)
    private Integer viewCount;  // 浏览量
    private Integer likeCount;  // 点赞数
    private Integer dislikeCount;// 点踩数
    private String images;      // 图片(多图逗号分隔)

    @TableField("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String authorName; // 发帖人昵称

    @TableField(exist = false)
    private String authorAvatar; // 发帖人头像

    @TableField(exist = false)
    private Boolean isLiked; // 当前用户是否已点赞

    @TableField(exist = false)
    private Integer feedType;

    @TableField(exist = false)
    private Boolean isDisliked;

    @TableField(exist = false)
    private Boolean isCollected;

    private Integer commentCount;

    private Integer collectCount;
}
