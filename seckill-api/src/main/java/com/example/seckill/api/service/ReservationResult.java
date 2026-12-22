package com.example.seckill.api.service;

record ReservationResult(int code, String detail, long remainingStock) {
    static final int RESERVED = 0;
    static final int DUPLICATE = 1;
    static final int SOLD_OUT = -1;
    static final int LIMIT_EXCEEDED = -2;
    static final int NOT_READY = -3;
    static final int IDEMPOTENCY_CONFLICT = -4;
}

