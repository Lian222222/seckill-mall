package com.example.seckill.common.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public record UpdateSkuRequest(
        @DecimalMin(value = "0.01") BigDecimal price,
        @Min(1) @Max(100) Integer perUserLimit,
        Boolean enabled,
        @Min(0) Integer addStock
) {
}
