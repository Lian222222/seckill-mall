package com.example.seckill.order.service;

import com.example.seckill.order.repository.CancelCacheTask;
import com.example.seckill.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderCacheSyncService {
    private static final Logger log = LoggerFactory.getLogger(OrderCacheSyncService.class);

    private final OrderRepository repository;
    private final OrderRedisService redis;

    public OrderCacheSyncService(OrderRepository repository, OrderRedisService redis) {
        this.repository = repository;
        this.redis = redis;
    }

    /**
     * 读取 MySQL 事务性任务表并同步 Redis。任务只有确认 Redis 成功后才会标记 DONE。
     */
    public int syncPendingTasks(int batchSize) {
        List<CancelCacheTask> tasks = repository.findPendingCancelTasks(batchSize);
        int synced = 0;
        for (CancelCacheTask task : tasks) {
            try {
                long result = redis.releaseCancelled(
                        task.requestId(),
                        task.orderNo(),
                        task.skuId(),
                        task.userId(),
                        task.quantity()
                );
                if (result >= 0) {
                    repository.markCancelTaskDone(task.id());
                    synced++;
                } else {
                    repository.incrementCancelTaskRetry(task.id());
                }
            } catch (Exception ex) {
                repository.incrementCancelTaskRetry(task.id());
                log.warn("取消订单缓存同步失败 requestId={}: {}", task.requestId(), ex.getMessage());
            }
        }
        return synced;
    }
}

