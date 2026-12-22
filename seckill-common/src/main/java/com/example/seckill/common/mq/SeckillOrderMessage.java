package com.example.seckill.common.mq;

/**
 * API 服务发给订单服务的消息。金额不在这里，消费端会从数据库读取活动价，避免信任上游。
 */
public record SeckillOrderMessage(
        String requestId,
        String orderNo,
        long userId,
        long skuId,
        int quantity
) {
}

