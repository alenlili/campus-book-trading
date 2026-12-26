package com.campus.system.entity.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CommentVO {
    private Long id;
    private Long parentId;
    private String content;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createTime;

    // 留言人画像
    private Long userId;
    private String nickname;
    private String avatar;
    private Boolean isSeller; // 留言人是否为该书卖家

    // 被回复人画像 (楼中楼专用)
    private Long replyToUserId;
    private String replyToNickname;

    // 子评论列表 (楼中楼)
    private List<CommentVO> children;

    private Integer relationStatus;
}
