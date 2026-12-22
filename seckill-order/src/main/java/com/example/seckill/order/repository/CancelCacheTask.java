package com.example.seckill.order.repository;

public record CancelCacheTask(
        long id,
        String requestId,
        String orderNo,
        long skuId,
        long userId,
        int quantity,
        int retryCount
) {
}
