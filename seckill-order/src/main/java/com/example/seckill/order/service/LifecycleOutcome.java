package com.example.seckill.order.service;

public record LifecycleOutcome(int code, String message, String orderStatus) {
    public static LifecycleOutcome success(String status) {
        return new LifecycleOutcome(0, "ok", status);
    }

    public static LifecycleOutcome failure(int code, String message) {
        return new LifecycleOutcome(code, message, null);
    }
}

