package com.campus.system.interceptor;

import com.campus.system.service.auth.SessionService.Login;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public final class AccessPolicy {
    private AccessPolicy() {}
    private static final Set<String> PUBLIC = Set.of(
            "/user/info/{id}", "/book/user/{userId}", "/category/list", "/book/list",
            "/book/search", "/book/campuses", "/book/isbn/{isbn}", "/book/cover", "/book/detail/{id}",
            "/banner/list", "/announcement/recent", "/comment/list", "/post/list", "/post/detail",
            "/community/list", "/community/user-space/{userId}", "/relation/status/{targetId}", "/relation/list",
            "/address/sellerLocation/{sellerId}", "/review/list/user", "/review/list/book/{bookId}",
            "/review/stats/book/{bookId}", "/user/sites");
    public static final Set<String> ENTRY = Set.of("/user/login","/user/adminLogin","/user/register",
            "/team/login","/order/alipay/notify");

    public static boolean guest(String method, String path) {
        return method.equals("GET") && PUBLIC.contains(path);
    }

    // 使用 Spring 实际匹配的控制器路径，避免在原始 URL 上重复解析路径参数。
    public static boolean permits(Login login, String path) {
        boolean staff = login.memberId() != null;
        List<String> grants = Arrays.asList(login.permissions().split(","));
        if (path.startsWith("/admin/") || path.startsWith("/seller/")) {
            int type = path.startsWith("/admin/") ? 2 : 1;
            return login.type() == type && (!staff || grants.contains(path.split("/")[2]));
        }
        if (path.equals("/team") || path.startsWith("/team/")) {
            return !staff && (login.type() == 1 || login.type() == 2);
        }
        if (path.equals("/file/feedback/{id}/{index}")) {
            return login.type() == 2 && (!staff || grants.contains("feedback"));
        }
        if (path.equals("/file/message/{id}")) return !staff || grants.contains("chat");
        if (!staff || path.equals("/user/logout")) return true;

        // 订单、客服、评论沿用商城接口。未明确列出的个人接口对子账号关闭。
        if (path.equals("/file/upload") || path.equals("/file/delete")) {
            return grants.stream().anyMatch(Set.of("book","interact","chat","config")::contains);
        }
        if (path.equals("/file/ebook/{id}")) return grants.contains("book") || (login.type() == 2 && grants.contains("order"));
        if (login.type() != 1) return false;
        return switch (path) {
            case "/order/deliver/{id}", "/order/cancel/{id}", "/order/detail/{id}" -> grants.contains("order");
            case "/chat/send", "/chat/conversations", "/chat/history/{targetUserId}", "/chat/updateExt",
                    "/chat/myStatus", "/chat/unread", "/chat/read/{messageId}", "/order/activeChatOrders/{targetUserId}" -> grants.contains("chat");
            case "/comment/add", "/comment/addPost" -> grants.contains("interact");
            default -> false;
        };
    }
}
