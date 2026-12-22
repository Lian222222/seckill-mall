package com.example.seckill.common.dto;

public record SeckillAcceptedResponse(
        String requestId,
        String orderNo,
        String state,
        long remainingStock,
        boolean duplicate
) {
}

