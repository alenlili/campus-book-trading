package com.campus.system.service;

import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.dto.ConversationDTO;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;
import java.util.function.BiConsumer;

public interface IChatMessageService extends IService<ChatMessage> {
    ChatMessage sendMessage(ChatMessage message, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher);

    List<ChatMessage> getHistory(Long targetUserId, Long currentUserId);

    void markRead(Long messageId, Long currentUserId);

    List<ConversationDTO> getConversations(Long currentUserId);

    ChatMessage updateMessageExt(ChatMessage msg, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher);

    Integer getMyStatus(Long currentUserId);

    /** 按类型读取社区互动通知。 */
    List<ChatMessage> getCommunityNotices(Long currentUserId, Integer type);

    void deleteCommunityNotice(Long msgId, Long currentUserId);

    // type 为空时清除全部社区通知。
    void clearCommunityNotices(Long currentUserId, Integer type);
}
