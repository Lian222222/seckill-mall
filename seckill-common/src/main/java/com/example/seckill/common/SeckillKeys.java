package com.example.seckill.common;

/**
 * {@code {core}} 是 Redis Cluster 的 hash tag，让一次 Lua 脚本访问的 key 落在同一槽位。
 * 本示例只有一条核心链路，因此使用固定 tag；按活动分片时可改为活动维度。
 */
public final class SeckillKeys {
    private static final String PREFIX = "seckill:{core}:";

    private SeckillKeys() {
    }

    public static String request(String requestId) {
        return PREFIX + "request:" + requestId;
    }

    public static String fingerprint(String requestId) {
        return PREFIX + "request:fingerprint:" + requestId;
    }

    public static String payload(String requestId) {
        return PREFIX + "request:payload:" + requestId;
    }

    public static String resultOrderNo(String requestId) {
        return PREFIX + "request:order-no:" + requestId;
    }

    public static String requestOwner(String requestId) {
        return PREFIX + "request:owner:" + requestId;
    }

    public static String stock(long skuId) {
        return PREFIX + "stock:" + skuId;
    }

    public static String perUserLimit(long skuId) {
        return PREFIX + "limit:" + skuId;
    }

    public static String productName(long skuId) {
        return PREFIX + "product-name:" + skuId;
    }

    public static String price(long skuId) {
        return PREFIX + "price:" + skuId;
    }

    public static String totalStock(long skuId) {
        return PREFIX + "total-stock:" + skuId;
    }

    public static String category(long skuId) {
        return PREFIX + "category:" + skuId;
    }

    public static String subtitle(long skuId) {
        return PREFIX + "subtitle:" + skuId;
    }

    public static String originalPrice(long skuId) {
        return PREFIX + "original-price:" + skuId;
    }

    public static String imageCode(long skuId) {
        return PREFIX + "image-code:" + skuId;
    }

    public static String accentColor(long skuId) {
        return PREFIX + "accent-color:" + skuId;
    }

    public static String tag(long skuId) {
        return PREFIX + "tag:" + skuId;
    }

    public static String products() {
        return PREFIX + "products";
    }

    public static String userBought(long skuId, long userId) {
        return PREFIX + "user:" + skuId + ":" + userId;
    }

    public static String pending() {
        return PREFIX + "pending-delivery";
    }
}

