package com.example.seckill.order.service;

import com.example.seckill.common.SeckillKeys;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderRedisService {
    private final StringRedisTemplate redis;
    private final RedisScript<Long> beginProcessingScript;
    private final RedisScript<Long> markCreatedScript;
    private final RedisScript<Long> compensateOrderScript;
    private final RedisScript<Long> releaseCancelledScript;

    public OrderRedisService(
            StringRedisTemplate redis,
            RedisScript<Long> beginProcessingScript,
            RedisScript<Long> markCreatedScript,
            RedisScript<Long> compensateOrderScript,
            RedisScript<Long> releaseCancelledScript
    ) {
        this.redis = redis;
        this.beginProcessingScript = beginProcessingScript;
        this.markCreatedScript = markCreatedScript;
        this.compensateOrderScript = compensateOrderScript;
        this.releaseCancelledScript = releaseCancelledScript;
    }

    /**
     * 1 = 可以继续落单；0 = 已是成功状态；-1 = 已被补偿，忽略迟到消息。
     */
    public int beginProcessing(String requestId) {
        Long result = redis.execute(
                beginProcessingScript,
                List.of(SeckillKeys.request(requestId)),
                requestId
        );
        return result == null ? -1 : result.intValue();
    }

    public long markCreated(String requestId, String orderNo) {
        Long result = redis.execute(
                markCreatedScript,
                List.of(
                        SeckillKeys.request(requestId),
                        SeckillKeys.payload(requestId),
                        SeckillKeys.fingerprint(requestId),
                        SeckillKeys.pending(),
                        SeckillKeys.resultOrderNo(requestId)
                ),
                requestId,
                orderNo
        );
        return result == null ? 0 : result;
    }

    public boolean compensate(String requestId, long skuId, long userId, int quantity) {
        Long changed = redis.execute(
                compensateOrderScript,
                List.of(
                        SeckillKeys.request(requestId),
                        SeckillKeys.payload(requestId),
                        SeckillKeys.fingerprint(requestId),
                        SeckillKeys.stock(skuId),
                        SeckillKeys.userBought(skuId, userId),
                        SeckillKeys.pending()
                ),
                requestId,
                String.valueOf(quantity)
        );
        return changed != null && changed == 1L;
    }

    /**
     * -1 表示 Redis 尚未就绪，任务需要重试；0/1/2 均表示已处理完成。
     */
    public long releaseCancelled(
            String requestId,
            String orderNo,
            long skuId,
            long userId,
            int quantity
    ) {
        Long result = redis.execute(
                releaseCancelledScript,
                List.of(
                        SeckillKeys.request(requestId),
                        SeckillKeys.stock(skuId),
                        SeckillKeys.userBought(skuId, userId),
                        SeckillKeys.resultOrderNo(requestId)
                ),
                requestId,
                orderNo,
                String.valueOf(quantity)
        );
        return result == null ? -1 : result;
    }
}

