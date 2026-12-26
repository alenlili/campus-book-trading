package com.campus.system.service.cache;

public final class RedisCacheKeys {
    public static final String CATEGORY_LIST = "campus:cache:category:list";
    public static final String BANNER_LIST = "campus:cache:banner:list";
    public static final String ANNOUNCEMENT_RECENT = "campus:cache:announcement:recent";
    public static final String ADMIN_DASHBOARD = "campus:cache:dashboard:admin";
    public static final String SELLER_DASHBOARD_PREFIX = "campus:cache:dashboard:seller:";
    public static final String USER_AUTH_PREFIX = "campus:cache:user:auth:";

    public static String sellerDashboard(Long sellerId) {
        return SELLER_DASHBOARD_PREFIX + sellerId;
    }

    public static String userAuth(Long userId) {
        return USER_AUTH_PREFIX + userId;
    }

    public static String unread(Long userId) {
        return "campus:unread:" + userId;
    }

    private RedisCacheKeys() {
    }
}
