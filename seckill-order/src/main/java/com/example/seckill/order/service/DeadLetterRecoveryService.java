package com.example.seckill.order.service;

import com.example.seckill.common.dto.OrderView;
import com.example.seckill.common.mq.SeckillOrderMessage;
import com.example.seckill.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 重试耗尽后的最终判定：先查 MySQL。
 * 如果订单其实已提交（例如提交后 Redis 短暂不可用），恢复成功状态；否则回滚 Redis 预扣。
 */
@Service
public class DeadLetterRecoveryService {
    private static final Logger log = LoggerFactory.getLogger(DeadLetterRecoveryService.class);

    private final OrderRepository repository;
    private final OrderRedisService redis;

    public DeadLetterRecoveryService(OrderRepository repository, OrderRedisService redis) {
        this.repository = repository;
        this.redis = redis;
    }

    public void recover(SeckillOrderMessage message) {
        Optional<OrderView> existing = repository.findViewByRequestId(message.requestId());
        if (existing.isPresent()) {
            redis.markCreated(message.requestId(), existing.get().orderNo());
            log.info("死信补偿发现订单已提交，恢复成功状态 requestId={}", message.requestId());
            return;
        }

        boolean compensated = redis.compensate(
                message.requestId(),
                message.skuId(),
                message.userId(),
                message.quantity()
        );
        log.warn("死信补偿完成 requestId={}, compensated={}", message.requestId(), compensated);
    }
}

