package com.example.seckill.api.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Redis 中 pending-delivery 集合承担“待投递记录”的作用：
 * API 在预扣之后崩溃、Rabbit 确认超时，都不会让这笔预扣永久悬挂。
 */
@Component
public class ReservationRecoveryJob {
    private final SeckillOrderApplicationService service;

    public ReservationRecoveryJob(SeckillOrderApplicationService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${seckill.recovery-interval-ms:5000}")
    public void recover() {
        service.retryPending();
    }
}

