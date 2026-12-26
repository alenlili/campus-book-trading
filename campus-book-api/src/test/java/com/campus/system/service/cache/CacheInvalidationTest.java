package com.campus.system.service.cache;

import com.campus.system.entity.ChatMessage;
import org.apache.ibatis.binding.MapperMethod;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Invocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CacheInvalidationTest {
    private final RedisCacheService cache = mock(RedisCacheService.class);
    private final BookFeedCache feed = mock(BookFeedCache.class);
    private final CacheInvalidation plugin = new CacheInvalidation(cache, feed);

    @AfterEach
    void cleanup() {
        TransactionSynchronizationManager.clear();
    }

    private Object update(String id, Object param) throws Throwable {
        Executor executor = mock(Executor.class);
        MappedStatement statement = mock(MappedStatement.class);
        when(statement.getId()).thenReturn("mapper." + id);
        when(executor.update(statement, param)).thenReturn(1);
        return plugin.intercept(new Invocation(executor,
                Executor.class.getMethod("update", MappedStatement.class, Object.class),
                new Object[] {statement, param}));
    }

    @Test
    void mapperWithOnlyNamedParametersCanInvalidateFeed() throws Throwable {
        var params = new MapperMethod.ParamMap<Object>();
        params.put("id", 9L);
        assertEquals(1, update("OrderMapper.restoreStock", params));
        verify(feed).invalidate();
        verify(cache).delete(RedisCacheKeys.ADMIN_DASHBOARD);
    }

    @Test
    void unreadInvalidatedOnlyForRecipientAfterCommit() throws Throwable {
        TransactionSynchronizationManager.initSynchronization();
        ChatMessage message = new ChatMessage();
        message.setToUserId(19L);
        update("ChatMessageMapper.insert", message);
        verifyNoInteractions(cache);
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(cache).delete(RedisCacheKeys.unread(19L));
        verifyNoMoreInteractions(cache);
    }

    @Test
    void rolledBackEditLeavesPreviousRankingInPlace() throws Throwable {
        TransactionSynchronizationManager.initSynchronization();
        update("BookMapper.updateById", 3L);
        TransactionSynchronizationManager.getSynchronizations().forEach(
                s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
        verifyNoInteractions(cache, feed);
    }
}
