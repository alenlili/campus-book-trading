package com.campus.system.service.impl;

import com.campus.system.entity.Book;
import com.campus.system.entity.ChatMessage;
import com.campus.system.mapper.BookMapper;
import com.campus.system.mapper.OrderMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatPayloadTest {
    private final ObjectMapper json = new ObjectMapper();
    private final BookMapper books = mock(BookMapper.class);
    private final ChatPayload payload = new ChatPayload(json, books, mock(OrderMapper.class));
    private final ChatMessage message = new ChatMessage();

    @Test
    void offerUsesCurrentBookAndServerLifetime() throws Exception {
        Book book = new Book();
        book.setId(13L);
        book.setUserId(9L);
        book.setTitle("数学分析");
        book.setStatus((byte) 1);
        book.setPrice(BigDecimal.TEN);
        when(books.selectById(13L)).thenReturn(book);
        message.setMsgType(2);
        message.setExtData("""
                {"bookId":13,"bookTitle":"其他书名","customPrice":5.5,"status":1,"expireTime":1}
                """);
        assertThrows(IllegalArgumentException.class, () -> payload.prepare(message, 8L));
        payload.prepare(message, 9L);
        var data = json.readTree(message.getExtData());
        assertEquals("数学分析", data.get("bookTitle").asText());
        assertEquals(0, data.get("status").asInt());
        assertEquals(300_000, data.get("expireTime").asLong() - data.get("createTime").asLong());
    }

    @Test
    void attachmentsRequireOwnChatUpload() {
        message.setMsgType(5);
        message.setExtData("""
                {"url":"/upload/message/9-00000000000000000000000000000000.pdf","fileName":"笔记.pdf"}
                """);
        assertThrows(IllegalArgumentException.class, () -> payload.prepare(message, 8L));
        assertDoesNotThrow(() -> payload.prepare(message, 9L));
        message.setMsgType(4);
        assertThrows(IllegalArgumentException.class, () -> payload.prepare(message, 9L));
    }

    @Test
    void ordinaryTextCannotCarryCardData() {
        message.setMsgType(0);
        message.setExtData("{}");
        payload.prepare(message, 3L);
        assertNull(message.getExtData());
    }
}
