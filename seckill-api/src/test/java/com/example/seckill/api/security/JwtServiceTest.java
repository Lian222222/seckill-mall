package com.example.seckill.api.security;

import com.example.seckill.api.config.AuthProperties;
import com.example.seckill.common.dto.UserProfile;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    @Test
    void createsAndParsesSignedUserToken() {
        AuthProperties properties = new AuthProperties();
        properties.setJwtSecret("test-secret-key-with-at-least-32-characters");
        properties.setExpirationSeconds(3600);
        JwtService jwtService = new JwtService(properties);

        String token = jwtService.createToken(new UserProfile(7L, "alice", "小爱", "USER"));
        AuthUser parsed = jwtService.parseToken(token);

        assertThat(parsed.id()).isEqualTo(7L);
        assertThat(parsed.username()).isEqualTo("alice");
        assertThat(parsed.displayName()).isEqualTo("小爱");
        assertThat(parsed.role()).isEqualTo("USER");
    }
}
