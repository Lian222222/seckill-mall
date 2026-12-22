package com.example.seckill.order.service;

import com.example.seckill.order.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class OrderLifecycleJobs {
    private final OrderLifecycleService lifecycleService;
    private final OrderCacheSyncService cacheSyncService;
    private final OrderRepository repository;
    private final int timeoutMinutes;

    public OrderLifecycleJobs(
            OrderLifecycleService lifecycleService,
            OrderCacheSyncService cacheSyncService,
            OrderRepository repository,
            @Value("${seckill.order.timeout-minutes:1440}") int timeoutMinutes
    ) {
        this.lifecycleService = lifecycleService;
        this.cacheSyncService = cacheSyncService;
        this.repository = repository;
        this.timeoutMinutes = timeoutMinutes;
    }

    @Scheduled(fixedDelayString = "${seckill.order.cache-sync-interval-ms:3000}")
    public void syncCancelledOrderCache() {
        cacheSyncService.syncPendingTasks(100);
    }

    @Scheduled(fixedDelayString = "${seckill.order.timeout-scan-interval-ms:30000}")
    public void closeExpiredOrders() {
        List<String> expired = repository.findExpiredCreatedRequestIds(
                LocalDateTime.now().minusMinutes(timeoutMinutes),
                100
        );
        for (String requestId : expired) {
            lifecycleService.cancel(requestId, null);
        }
    }
}
