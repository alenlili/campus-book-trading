package com.campus.system.service.cache;

import com.campus.system.entity.User;
import com.campus.system.mapper.UserMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class UserAuthCacheService {
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RedisCacheService redisCacheService;

    public CachedUserAuth getUserAuth(Long userId) {
        return redisCacheService.getOrLoad(
                RedisCacheKeys.userAuth(userId),
                new TypeReference<CachedUserAuth>() {
                },
                Duration.ofSeconds(60),
                () -> loadUserAuth(userId)
        );
    }

    public void invalidateUserAuth(Long userId) {
        CacheInvalidation.afterCommit(() -> redisCacheService.delete(RedisCacheKeys.userAuth(userId)));
    }

    private CachedUserAuth loadUserAuth(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return null;
        }

        CachedUserAuth auth = new CachedUserAuth();
        auth.setUserId(user.getId());
        auth.setUserType(user.getUserType() != null ? user.getUserType().intValue() : null);
        auth.setStatus(user.getStatus());
        return auth;
    }
}
