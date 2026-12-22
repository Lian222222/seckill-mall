package com.example.seckill.common.dto;

import java.math.BigDecimal;

public record SeckillOrderStatusResponse(
        String requestId,
        String state,
        String orderNo,
        Long userId,
        Long skuId,
        Integer quantity,
        BigDecimal amount,
        String orderStatus
) {
}

