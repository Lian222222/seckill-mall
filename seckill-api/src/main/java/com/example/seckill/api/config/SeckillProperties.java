package com.example.seckill.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "seckill")
public class SeckillProperties {
    private long confirmTimeoutMs = 3000;
    private long pendingTimeoutMs = 15000;
    private int recoveryBatchSize = 100;

    public long getConfirmTimeoutMs() {
        return confirmTimeoutMs;
    }

    public void setConfirmTimeoutMs(long confirmTimeoutMs) {
        this.confirmTimeoutMs = confirmTimeoutMs;
    }

    public long getPendingTimeoutMs() {
        return pendingTimeoutMs;
    }

    public void setPendingTimeoutMs(long pendingTimeoutMs) {
        this.pendingTimeoutMs = pendingTimeoutMs;
    }

    public int getRecoveryBatchSize() {
        return recoveryBatchSize;
    }

    public void setRecoveryBatchSize(int recoveryBatchSize) {
        this.recoveryBatchSize = recoveryBatchSize;
    }
}

