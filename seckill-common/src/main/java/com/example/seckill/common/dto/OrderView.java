package com.example.seckill.common.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderView(
        String orderNo,
        String requestId,
        long userId,
        long skuId,
        int quantity,
        BigDecimal amount,
        String status,
        LocalDateTime createdAt
) {
}

