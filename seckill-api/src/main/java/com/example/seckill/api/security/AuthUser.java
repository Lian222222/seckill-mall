package com.example.seckill.api.security;

public record AuthUser(long id, String username, String displayName, String role) {
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}

