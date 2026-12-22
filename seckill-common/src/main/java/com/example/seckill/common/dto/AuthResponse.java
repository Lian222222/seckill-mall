package com.example.seckill.common.dto;

public record AuthResponse(String token, long expiresInSeconds, UserProfile user) {
}
