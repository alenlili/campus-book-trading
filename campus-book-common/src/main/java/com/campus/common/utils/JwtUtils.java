package com.campus.common.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtUtils {
    public static final Duration TTL = Duration.ofDays(1);
    private final SecretKey key;

    public JwtUtils(@Value("${campus.jwt-secret}") String secret) {
        if (secret.isBlank() || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("请设置至少 32 字节的 JWT_SECRET");
        }
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // 只在令牌中保存会话编号，身份信息和授权范围由服务器提供。
    public String issue(String sessionId) {
        Instant now = Instant.now();
        return Jwts.builder().id(sessionId).issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(TTL))).signWith(key).compact();
    }

    public String sessionId(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            return claims.getExpiration() == null ? null : claims.getId();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
