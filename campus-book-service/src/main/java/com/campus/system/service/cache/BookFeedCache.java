package com.campus.system.service.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

@Service
public class BookFeedCache {
    private static final String LATEST = "mall:books:latest:v1";
    private static final String HOT = "mall:books:hot:v1";
    private final RedisCacheService cache;

    public BookFeedCache(RedisCacheService cache) {
        this.cache = cache;
    }

    // 只缓存公共榜单的顺序，库存、价格、卖家状态在展示时重新核验。
    public record Ranking(List<Long> ids, long total) {}

    public Ranking firstPage(String sort, Supplier<Ranking> load) {
        return cache.getOrLoad("hot".equals(sort) ? HOT : LATEST,
                new TypeReference<Ranking>() {}, Duration.ofSeconds(60), load);
    }

    public void invalidate() {
        cache.delete(LATEST, HOT);
    }
}
