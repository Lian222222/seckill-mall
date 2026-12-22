package com.example.seckill.common.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * requestId 由调用方生成并复用，是跨 HTTP 重试、消息重投和数据库写入的幂等键。
 * 用户身份由 JWT 登录态决定，不再接收客户端传入的 userId。
 */
public record SeckillOrderRequest(
        @NotBlank
        @Size(max = 64)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "只能包含字母、数字、下划线和连字符")
        String requestId,

        @NotNull @Positive
        Long skuId,

        @NotNull @Min(1) @Max(100)
        Integer quantity
) {
}

