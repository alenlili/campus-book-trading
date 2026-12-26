package com.campus.system.entity.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ConversationDTO {
    private Long contactId;       // 对方的用户 ID
    private String contactName;   // 对方昵称 (从 user 表联查)
    private String contactAvatar; // 对方头像 (从 user 表联查)

    private String latestMessage; // 会话中的最后一条消息
    private Integer msgType;      // 会话中最后一条消息的类型。
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastTime; // 最新消息的时间

    private Integer unreadCount;  // 对方发给我，且我还没读的消息总数
}
