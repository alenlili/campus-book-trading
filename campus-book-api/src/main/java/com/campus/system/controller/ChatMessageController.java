package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.dto.ConversationDTO;
import com.campus.system.service.IChatMessageService;
import com.campus.system.websocket.ChatWebSocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

@RestController
@RequestMapping("/system/chat")
public class ChatMessageController {
    @Autowired
    private IChatMessageService chatMessageService;

    @Autowired
    private ChatWebSocketServer chatSocket;

    private Long getUserId(HttpServletRequest request) {
        return Long.valueOf(request.getAttribute("currentUserId").toString());
    }

    @PostMapping("/send")
    public Result sendMessage(@RequestBody ChatMessage message, HttpServletRequest request) {
        try {
            ChatMessage savedMsg = chatMessageService.sendMessage(message, getUserId(request), chatSocket::sendToUser);
            return Result.success(savedMsg);
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @GetMapping("/history/{targetUserId}")
    public Result getHistory(@PathVariable("targetUserId") Long targetUserId, HttpServletRequest request) {
        List<ChatMessage> list = chatMessageService.getHistory(targetUserId, getUserId(request));
        return Result.success(list);
    }

    @PutMapping("/read/{messageId}")
    public Result<Void> markRead(@PathVariable Long messageId, HttpServletRequest request) {
        chatMessageService.markRead(messageId, getUserId(request));
        return Result.success(null);
    }

    @GetMapping("/conversations")
    public Result getConversations(HttpServletRequest request) {
        List<ConversationDTO> list = chatMessageService.getConversations(getUserId(request));
        return Result.success(list);
    }

    // 此接口仅允许发卡人撤销卡片，核销由订单事务完成。
    @PutMapping("/updateExt")
    public Result updateMessageExt(@RequestBody ChatMessage msg, HttpServletRequest request) {
        try {
            ChatMessage updatedMsg = chatMessageService.updateMessageExt(msg, getUserId(request), chatSocket::sendToUser);
            return Result.success(updatedMsg);
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @GetMapping("/myStatus")
    public Result getMyStatus(HttpServletRequest request) {
        Integer status = chatMessageService.getMyStatus(getUserId(request));
        return Result.success(status);
    }

    @GetMapping("/community-notices")
    public Result getCommunityNotices(
            @RequestParam(value = "type", required = false) Integer type,
            HttpServletRequest request) {
        List<ChatMessage> list = chatMessageService.getCommunityNotices(getUserId(request), type);
        return Result.success(list);
    }

    @DeleteMapping("/community-notices/{id}")
    public Result deleteCommunityNotice(@PathVariable("id") Long id, HttpServletRequest request) {
        chatMessageService.deleteCommunityNotice(id, getUserId(request));
        return Result.success(null);
    }

    @DeleteMapping("/community-notices/clear")
    public Result clearCommunityNotices(
            @RequestParam(value = "type", required = false) Integer type,
            HttpServletRequest request) {
        chatMessageService.clearCommunityNotices(getUserId(request), type);
        return Result.success(null);
    }

    @Autowired
    private com.campus.system.service.cache.RedisCacheService cache;

    @GetMapping("/unread")
    public Result<Long> unread(@RequestAttribute Long currentUserId) {
        // 社区提醒有独立的入口，不计入私聊角标。
        long count = cache.getOrLoad(com.campus.system.service.cache.RedisCacheKeys.unread(currentUserId),
                new com.fasterxml.jackson.core.type.TypeReference<Long>() {}, java.time.Duration.ofSeconds(45),
                () -> chatMessageService.lambdaQuery().eq(ChatMessage::getToUserId,currentUserId)
                        .eq(ChatMessage::getIsRead,0).lt(ChatMessage::getMsgType,6).count());
        return Result.success(count);
    }
}
