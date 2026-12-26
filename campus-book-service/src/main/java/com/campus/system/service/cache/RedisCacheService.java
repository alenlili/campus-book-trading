package com.campus.system.service.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

@Slf4j
@Service
public class RedisCacheService {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    public <T> T getOrLoad(String key, TypeReference<T> typeReference, Duration ttl, Supplier<T> loader) {
        Optional<T> cachedValue = get(key, typeReference);
        if (cachedValue.isPresent()) {
            return cachedValue.get();
        }

        T value = loader.get();
        if (value != null) {
            set(key, value, ttl);
        }
        return value;
    }

    public <T> Optional<T> get(String key, TypeReference<T> typeReference) {
        try {
            String json = stringRedisTemplate.opsForValue().get(key);
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.ofNullable(objectMapper.readValue(json, typeReference));
        } catch (Exception e) {
            log.warn("Read redis cache failed, key={}", key);
            return Optional.empty();
        }
    }

    public void set(String key, Object value, Duration ttl) {
        try {
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception e) {
            log.warn("Write redis cache failed, key={}", key);
        }
    }

    public void delete(String... keys) {
        for (String key : keys) {
            try {
                stringRedisTemplate.delete(key);
            } catch (Exception e) {
                log.warn("Delete redis cache failed, key={}", key);
            }
        }
    }
}
