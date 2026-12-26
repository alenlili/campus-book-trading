package com.campus.system.entity.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class InteractionDTO {
    // 触发动作的人 (张三)
    private Long triggerUserId;
    private String triggerUserName;
    private String triggerUserAvatar;

    // 动作类型 (3:赞, 1:收藏/关注, 6:回复)
    private Integer actionType;

    // 被回复或点赞的原文。
    private Long targetId;
    private Integer targetType; // 1:留言 2:帖子
    private String targetContent; // 被评论/点赞的内容摘要 (帖子标题 或 评论截取)

    // 对方的回复内容。
    private String replyContent;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
