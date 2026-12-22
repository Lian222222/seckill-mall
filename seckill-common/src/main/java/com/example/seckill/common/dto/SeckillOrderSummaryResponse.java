package com.example.seckill.common.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SeckillOrderSummaryResponse(
        String requestId,
        String state,
        String orderNo,
        long userId,
        long skuId,
        int quantity,
        BigDecimal amount,
        LocalDateTime createdAt,
        String orderStatus
) {
}


