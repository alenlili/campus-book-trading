package com.campus.system.service.auth;

import com.campus.common.utils.JwtUtils;
import com.campus.system.service.cache.CachedUserAuth;
import com.campus.system.service.cache.UserAuthCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SessionService {
    private final JwtUtils jwt;
    private final StringRedisTemplate redis;
    private final UserAuthCacheService users;
    private final TeamService teams;

    public record Login(long userId, int type, Long memberId, int revision, String permissions) {}

    public String open(long userId, Long memberId, int revision) {
        String id = UUID.randomUUID().toString();
        String version = redis.opsForValue().get("campus:version:" + userId);
        String session = userId + ":" + (memberId == null ? 0 : memberId) + ":" + revision + ":" + version;
        redis.opsForValue().set("campus:session:" + id, session, JwtUtils.TTL);
        return jwt.issue(id);
    }

    public Login resolve(String token) {
        String id = jwt.sessionId(token);
        if (id == null) return null;
        String value = redis.opsForValue().get("campus:session:" + id);
        if (value == null) return null;
        String[] fields = value.split(":");
        long userId = Long.parseLong(fields[0]);
        String version = redis.opsForValue().get("campus:version:" + userId);
        if (!String.valueOf(version).equals(fields[3])) return null;
        CachedUserAuth auth = users.getUserAuth(userId);
        if (auth == null || !Integer.valueOf(0).equals(auth.getStatus())) return null;
        long memberId = Long.parseLong(fields[1]);
        int type = auth.getUserType();
        if (memberId == 0) return new Login(userId, type, null, 0, "");
        int revision = Integer.parseInt(fields[2]);
        String permissions = teams.permissions(userId, memberId, revision, type);
        return permissions == null ? null : new Login(userId, type, memberId, revision, permissions);
    }

    public void close(String token) {
        String id = jwt.sessionId(token);
        if (id != null) redis.delete("campus:session:" + id);
    }

    // 改密与封禁需要同时撤销主账号和子账号的所有设备会话。
    public void revokeAll(long userId) {
        redis.opsForValue().set("campus:version:" + userId, UUID.randomUUID().toString(), JwtUtils.TTL);
    }
}
