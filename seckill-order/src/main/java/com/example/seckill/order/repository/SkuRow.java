package com.example.seckill.order.repository;

import java.math.BigDecimal;

public record SkuRow(
        long skuId,
        BigDecimal price,
        int availableStock,
        int perUserLimit,
        boolean enabled
) {
}

