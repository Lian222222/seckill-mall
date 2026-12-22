package com.example.seckill.api.exception;

import org.springframework.http.HttpStatus;

public class SeckillException extends RuntimeException {
    private final HttpStatus status;
    private final String reason;

    public SeckillException(HttpStatus status, String reason, String message) {
        super(message);
        this.status = status;
        this.reason = reason;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }
}

