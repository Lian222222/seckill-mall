package com.example.seckill.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

@Configuration
public class RedisScriptConfig {

    @Bean
    RedisScript<String> reserveScript() {
        return RedisScript.of(new ClassPathResource("lua/reserve.lua"), String.class);
    }

    @Bean
    RedisScript<Long> compensateScript() {
        return RedisScript.of(new ClassPathResource("lua/compensate.lua"), Long.class);
    }

    @Bean
    RedisScript<String> claimPendingScript() {
        return RedisScript.of(new ClassPathResource("lua/claim_pending.lua"), String.class);
    }
}

