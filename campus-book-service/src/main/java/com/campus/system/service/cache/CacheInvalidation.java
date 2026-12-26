package com.campus.system.service.cache;

import com.campus.system.entity.Book;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.Order;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Intercepts(@Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}))
public class CacheInvalidation implements Interceptor {
    private final RedisCacheService cache;
    private final BookFeedCache feed;

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        Object result = invocation.proceed();
        if (!(result instanceof Integer changed) || changed <= 0) return result;
        MappedStatement statement = (MappedStatement) invocation.getArgs()[0];
        String id = statement.getId();
        Object param = invocation.getArgs()[1];
        Object entity = param instanceof Map<?,?> map && map.containsKey("et") ? map.get("et") : param;
        if (entity instanceof ChatMessage message && message.getToUserId() != null) {
            afterCommit(() -> cache.delete(RedisCacheKeys.unread(message.getToUserId())));
        } else if (id.contains(".BookMapper.") || id.contains(".OrderMapper.") || id.contains(".UserMapper.")) {
            // 浏览量每次访问都会变化，热榜按短 TTL 刷新，避免读详情时反复冲掉整页缓存。
            if (id.endsWith("BookMapper.update") && statement.getBoundSql(param).getSql().contains("view_count = IFNULL")) {
                return result;
            }
            Long seller = entity instanceof Book b ? b.getUserId() : entity instanceof Order o ? o.getSellerId() : null;
            afterCommit(() -> {
                feed.invalidate();
                cache.delete(RedisCacheKeys.ADMIN_DASHBOARD);
                if (seller != null) cache.delete(RedisCacheKeys.sellerDashboard(seller));
            });
        } else if (id.contains(".FavoriteMapper.") || id.contains(".CategoryMapper.")) {
            afterCommit(feed::invalidate);
        }
        return result;
    }

    // 提交前清缓存会让并发读取把旧数据重新写回。非事务写入可立即失效。
    public static void afterCommit(Runnable task) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            task.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { task.run(); }
        });
    }
}
