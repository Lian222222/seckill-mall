package com.example.seckill.api.service;

import com.example.seckill.common.SeckillKeys;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class ReservationRedisService {
    private final StringRedisTemplate redis;
    private final RedisScript<String> reserveScript;
    private final RedisScript<Long> compensateScript;
    private final RedisScript<String> claimPendingScript;

    public ReservationRedisService(
            StringRedisTemplate redis,
            RedisScript<String> reserveScript,
            RedisScript<Long> compensateScript,
            RedisScript<String> claimPendingScript
    ) {
        this.redis = redis;
        this.reserveScript = reserveScript;
        this.compensateScript = compensateScript;
        this.claimPendingScript = claimPendingScript;
    }

    /**
     * 查重、限购、扣 Redis 库存、保存待投递消息，全部在一个 Lua 脚本中完成。
     */
    public ReservationResult reserve(
            String requestId,
            String fingerprint,
            long skuId,
            long userId,
            int quantity,
            String payload,
            long nowMillis
    ) {
        List<String> keys = List.of(
                SeckillKeys.request(requestId),
                SeckillKeys.fingerprint(requestId),
                SeckillKeys.payload(requestId),
                SeckillKeys.stock(skuId),
                SeckillKeys.userBought(skuId, userId),
                SeckillKeys.perUserLimit(skuId),
                SeckillKeys.pending(),
                SeckillKeys.requestOwner(requestId)
        );
        String raw = redis.execute(
                reserveScript,
                keys,
                requestId,
                fingerprint,
                String.valueOf(quantity),
                String.valueOf(nowMillis),
                payload,
                String.valueOf(userId)
        );
        if (raw == null) {
            return new ReservationResult(ReservationResult.NOT_READY, "NOT_READY", 0);
        }
        String[] parts = raw.split("\\|", 3);
        return new ReservationResult(
                Integer.parseInt(parts[0]),
                parts[1],
                Long.parseLong(parts[2])
        );
    }

    /**
     * 只有仍处于 PENDING 的预扣才会回滚；已落单或已补偿的请求不会被二次加库存。
     */
    public boolean compensate(String requestId, long skuId, long userId, int quantity) {
        Long changed = redis.execute(
                compensateScript,
                List.of(
                        SeckillKeys.request(requestId),
                        SeckillKeys.fingerprint(requestId),
                        SeckillKeys.payload(requestId),
                        SeckillKeys.stock(skuId),
                        SeckillKeys.userBought(skuId, userId),
                        SeckillKeys.pending()
                ),
                requestId,
                String.valueOf(quantity)
        );
        return changed != null && changed == 1L;
    }

    public Set<String> findDuePending(long cutoffMillis, int batchSize) {
        Set<String> ids = redis.opsForZSet().rangeByScore(
                SeckillKeys.pending(),
                Double.NEGATIVE_INFINITY,
                cutoffMillis,
                0,
                batchSize
        );
        return ids == null ? Set.of() : ids;
    }

    /**
     * 抢一笔重投租约，避免所有 API 实例同时重复扫描并投递同一条消息。
     */
    public String claimPending(String requestId, long cutoffMillis, long nowMillis) {
        return redis.execute(
                claimPendingScript,
                List.of(
                        SeckillKeys.pending(),
                        SeckillKeys.request(requestId),
                        SeckillKeys.payload(requestId)
                ),
                requestId,
                String.valueOf(cutoffMillis),
                String.valueOf(nowMillis)
        );
    }

    public void removePending(String requestId) {
        redis.opsForZSet().remove(SeckillKeys.pending(), requestId);
    }

    public String state(String requestId) {
        return redis.opsForValue().get(SeckillKeys.request(requestId));
    }

    public String resultOrderNo(String requestId) {
        return redis.opsForValue().get(SeckillKeys.resultOrderNo(requestId));
    }

    public Long ownerId(String requestId) {
        String owner = redis.opsForValue().get(SeckillKeys.requestOwner(requestId));
        return owner == null ? null : Long.parseLong(owner);
    }
}

