package com.example.seckill.common.dto;

import java.math.BigDecimal;

public record SeckillSkuView(
        long skuId,
        String productName,
        String subtitle,
        String category,
        BigDecimal price,
        BigDecimal originalPrice,
        int totalStock,
        long remainingStock,
        int perUserLimit,
        boolean enabled,
        String imageCode,
        String accentColor,
        String tag
) {
}


