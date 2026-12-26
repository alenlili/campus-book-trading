package com.campus.system.websocket;

import com.campus.system.service.auth.SessionService;
import com.campus.system.service.cache.CacheInvalidation;
import com.campus.system.entity.ChatMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketServer extends TextWebSocketHandler {
    private final SessionService sessions;
    private final ObjectMapper mapper;
    private final Map<Long, Map<WebSocketSession, String>> online = new ConcurrentHashMap<>();
    private final Map<WebSocketSession, Long> pending = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession socket) {
        socket.setTextMessageSizeLimit(2048);
        pending.put(socket,System.currentTimeMillis());
    }

    // 首帧携带凭据，避免 URL 和代理访问日志中出现令牌。身份只能取自服务器会话。
    @Override
    protected void handleTextMessage(WebSocketSession socket, TextMessage message) throws IOException {
        if (pending.remove(socket) == null) {
            socket.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        String token = message.getPayload();
        var login = sessions.resolve(token);
        if (!canSubscribe(login)) {
            socket.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        synchronized (socket) {
            if (!socket.isOpen()) return;
            socket.getAttributes().put("userId", login.userId());
            online.compute(login.userId(), (id, sockets) -> {
                if (sockets == null) sockets = new ConcurrentHashMap<>();
                sockets.put(socket, token);
                return sockets;
            });
            // 登记后再确认订阅。客户端收到确认后补读历史，发送方此时已能找到这条连接。
            try {
                socket.sendMessage(new TextMessage("{\"event\":\"ready\"}"));
            } catch (IOException | RuntimeException e) {
                disconnect(socket);
                throw e;
            }
            if (!socket.isOpen()) disconnect(socket);
        }
    }

    private static boolean canSubscribe(SessionService.Login login) {
        return login != null && (login.memberId() == null ||
                (login.type() == 1 && Arrays.asList(login.permissions().split(",")).contains("chat")));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession socket, CloseStatus status) {
        pending.remove(socket);
        disconnect(socket);
    }

    @Scheduled(fixedDelay = 10000)
    public void expirePending() {
        pending.forEach((socket,since) -> {
            if (System.currentTimeMillis() - since >= 10000 && pending.remove(socket) != null) close(socket);
        });
    }

    private void disconnect(WebSocketSession socket) {
        Long id = (Long) socket.getAttributes().get("userId");
        if (id == null) return;
        online.computeIfPresent(id, (key, sockets) -> {
            sockets.remove(socket);
            return sockets.isEmpty() ? null : sockets;
        });
    }

    private void close(WebSocketSession socket) {
        disconnect(socket);
        try {
            socket.close(CloseStatus.POLICY_VIOLATION);
        } catch (IOException ignored) {
            // 对端可能已经断开。
        }
    }

    public void sendToUser(Long userId, ChatMessage message) {
        // 订单回滚时不能通知对方。未在线的用户可从已保存的私信记录补读。
        CacheInvalidation.afterCommit(() -> {
            var sockets = online.get(userId);
            if (sockets == null) return;
            try {
                TextMessage frame = new TextMessage(mapper.writeValueAsString(message));
                sockets.forEach((socket, token) -> send(socket, token, frame));
            } catch (JsonProcessingException e) {
                log.warn("消息序列化失败");
            }
        });
    }

    private void send(WebSocketSession socket, String token, TextMessage frame) {
        try {
            if (!canSubscribe(sessions.resolve(token))) {
                close(socket);
                return;
            }
            synchronized (socket) {
                if (socket.isOpen()) socket.sendMessage(frame);
            }
        } catch (Exception e) {
            close(socket);
            log.debug("消息推送失败，已关闭连接");
        }
    }
}
