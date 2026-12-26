package com.campus.system.listener;

import com.campus.common.event.SystemNoticeEvent;
import com.campus.system.entity.ChatMessage;
import com.campus.system.service.IChatMessageService;
import com.campus.system.websocket.ChatWebSocketServer;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class SystemNoticeListener {
    private final IChatMessageService messages;
    private final ChatWebSocketServer chat;

    // 评价或留言提交后再异步通知。没有事务的普通互动也需要投递。
    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void handleSystemNotice(SystemNoticeEvent event) {
        ChatMessage message = new ChatMessage();
        message.setFromUserId(0L);
        message.setToUserId(event.getToUserId());
        message.setContent(event.getContent());
        message.setMsgType(event.getMsgType());
        message.setCreateTime(LocalDateTime.now());
        message.setExtData(event.getExtData());
        message.setIsRead((byte) 0);
        if (messages.save(message)) chat.sendToUser(event.getToUserId(), message);
    }
}
