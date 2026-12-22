package com.example.seckill.common;

/**
 * 一笔预扣在 Redis 中只会向前流转：
 * PENDING -> PROCESSING -> ORDER_CREATED（成功）；
 * PENDING/PROCESSING -> FAILED（确认数据库无订单后补偿）。
 */
public final class SeckillState {
    public static final String PENDING = "PENDING";
    public static final String PROCESSING = "PROCESSING";
    public static final String ORDER_CREATED = "ORDER_CREATED";
    public static final String CANCELLED = "CANCELLED";
    public static final String FAILED = "FAILED";

    private SeckillState() {
    }
}

