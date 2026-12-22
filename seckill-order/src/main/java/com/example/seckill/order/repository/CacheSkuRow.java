package com.example.seckill.order.repository;

import java.math.BigDecimal;

public record CacheSkuRow(
        long skuId,
        String productName,
        String subtitle,
        String category,
        BigDecimal price,
        BigDecimal originalPrice,
        int totalStock,
        int availableStock,
        int perUserLimit,
        boolean enabled,
        String imageCode,
        String accentColor,
        String tag
) {
}

