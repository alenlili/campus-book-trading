package com.campus.system.interceptor;

import com.campus.common.result.Result;
import com.campus.system.service.auth.SessionService;
import com.campus.system.service.auth.SessionService.Login;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {
    private final SessionService sessions;
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final JdbcTemplate jdbc;

    private static final DefaultRedisScript<Long> LIMIT = new DefaultRedisScript<>("""
            local count=redis.call('INCR', KEYS[1])
            if count==1 then redis.call('EXPIRE', KEYS[1],60) end
            return count
            """,Long.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if ("OPTIONS".equals(request.getMethod())) return true;
        String pattern = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        if (!pattern.startsWith("/system/")) return deny(response,403,"访问路径无效");
        String path = pattern.substring("/system".length());
        if (AccessPolicy.ENTRY.contains(path)) {
            if (path.equals("/order/alipay/notify")) return true;
            return withinLimit("entry:" + request.getRemoteAddr(), 30) || deny(response,429,"请求过于频繁，请稍后再试");
        }

        String header = request.getHeader("Authorization");
        Login login = header != null && header.startsWith("Bearer ") ? sessions.resolve(header.substring(7)) : null;
        boolean guest = AccessPolicy.guest(request.getMethod(), path);
        if (login == null) return guest || deny(response,401,"请重新登录");
        // 子账号浏览公开内容时按访客处理，避免读取主账号的个人资料和推荐偏好。
        if (guest && login.memberId() != null) return true;
        if (!AccessPolicy.permits(login,path)) return deny(response,403,"当前账号没有这项权限");
        if (login.memberId() != null && path.startsWith("/order/") && !path.contains("activeChatOrders")) {
            var variables = (Map<?,?>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
            Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM `order` WHERE id=? AND seller_id=?",
                    Integer.class, variables.get("id"), login.userId());
            if (!Integer.valueOf(1).equals(count)) return deny(response,403,"只能处理本店订单");
        }
        if (Set.of("/order/create","/order/batchCreate","/file/upload","/chat/send","/circles/topics","/circles/topics/{id}/replies","/user/updatePassword").contains(path)
                && !withinLimit(login.userId() + ":" + path, path.startsWith("/order") ? 15 : 60)) {
            return deny(response,429,"操作过于频繁，请稍后再试");
        }
        request.setAttribute("login",login);
        request.setAttribute("currentUserId",login.userId());
        return true;
    }

    private boolean withinLimit(String subject, int limit) {
        Long count = redis.execute(LIMIT,List.of("campus:rate:" + subject));
        return count != null && count <= limit;
    }

    private boolean deny(HttpServletResponse response, int code, String message) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        json.writeValue(response.getWriter(),Result.error(code,message));
        return false;
    }
}
