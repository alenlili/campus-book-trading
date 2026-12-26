package com.campus.system.websocket;

import com.campus.system.entity.ChatMessage;
import com.campus.system.service.auth.SessionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.HashMap;
import java.util.UUID;

import static org.mockito.Mockito.*;

class ChatWebSocketServerTest {
    private final SessionService sessions = mock(SessionService.class);
    private final ChatWebSocketServer server = new ChatWebSocketServer(sessions, new ObjectMapper());
    private final String credential = UUID.randomUUID().toString();

    private WebSocketSession socket() {
        WebSocketSession socket = mock(WebSocketSession.class);
        when(socket.getAttributes()).thenReturn(new HashMap<>());
        when(socket.isOpen()).thenReturn(true);
        server.afterConnectionEstablished(socket);
        return socket;
    }

    @Test
    void eachTabIsReadyBeforeDeliveryAndRevocationStopsTheNextPush() throws Exception {
        var first = socket();
        var second = socket();
        var login = new SessionService.Login(11L, 0, null, 1, "");
        when(sessions.resolve(credential)).thenReturn(login);
        for (var tab : new WebSocketSession[]{first, second}) {
            server.handleTextMessage(tab, new TextMessage(credential));
            verify(tab).sendMessage(argThat(frame -> "{\"event\":\"ready\"}".equals(frame.getPayload())));
        }
        server.afterConnectionClosed(first, CloseStatus.NORMAL);
        server.sendToUser(11L, new ChatMessage());
        verify(first, times(1)).sendMessage(any());
        verify(second, times(2)).sendMessage(any());
        when(sessions.resolve(credential)).thenReturn(null);
        server.sendToUser(11L, new ChatMessage());
        verify(second).close(CloseStatus.POLICY_VIOLATION);
        verify(second, times(2)).sendMessage(any());
    }

    @Test
    void teamMemberWithoutChatAccessCannotSubscribe() throws Exception {
        var tab = socket();
        when(sessions.resolve(credential)).thenReturn(new SessionService.Login(11L, 1, 8L, 1, "book,order"));
        server.handleTextMessage(tab, new TextMessage(credential));
        verify(tab).close(CloseStatus.POLICY_VIOLATION);
        verify(tab, never()).sendMessage(any());
    }
}
