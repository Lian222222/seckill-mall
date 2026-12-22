package com.example.seckill.order.service;

import com.example.seckill.common.mq.SeckillOrderMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class OrderMessageWorker {
    private static final Logger log = LoggerFactory.getLogger(OrderMessageWorker.class);

    private final OrderRedisService redis;
    private final OrderPersistenceService persistence;

    public OrderMessageWorker(OrderRedisService redis, OrderPersistenceService persistence) {
        this.redis = redis;
        this.persistence = persistence;
    }

    public void handle(SeckillOrderMessage message) {
        int transition = redis.beginProcessing(message.requestId());
        if (transition == 0) {
            log.info("幂等忽略已完成请求 requestId={}", message.requestId());
            return;
        }
        if (transition < 0) {
            log.info("忽略已补偿请求的迟到消息 requestId={}", message.requestId());
            return;
        }

        OrderResult result = persistence.createOrGet(message);
        // createOrGet 返回时事务已提交；若这一步 Redis 失败，MQ 重投会命中数据库唯一键并重试标记。
        long marked = redis.markCreated(message.requestId(), result.orderNo());
        if (marked != 1) {
            // 不 ACK，让 MQ 重投；死信流程会再次查询数据库并决定恢复或补偿。
            throw new IllegalStateException("无法将 Redis 预扣标记为 ORDER_CREATED");
        }
        log.info("订单处理成功 requestId={}, orderNo={}, existing={}",
                message.requestId(), result.orderNo(), result.existing());
    }
}

