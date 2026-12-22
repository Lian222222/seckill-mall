package com.example.seckill.order.repository;

import java.math.BigDecimal;

public record StoredOrder(
        String orderNo,
        String requestId,
        long userId,
        long skuId,
        int quantity,
        BigDecimal amount,
        String status
) {
}

