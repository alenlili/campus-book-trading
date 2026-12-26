package com.campus.system.service.admin;

import com.campus.system.entity.ChatMessage;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 后台管理 - 人工客服服务接口
 */
public interface IAdminChatService {
    ChatMessage replyUser(Long adminId, Long toUserId, String content, BiConsumer<Long, ChatMessage> wsPusher);

    List<Map<String, Object>> getSessions();

    List<ChatMessage> getServiceHistory(Long userId);

    void endService(Long toUserId, BiConsumer<Long, ChatMessage> wsPusher);
}
