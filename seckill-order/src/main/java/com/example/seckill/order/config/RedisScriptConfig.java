package com.example.seckill.order.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.RedisScript;

@Configuration
public class RedisScriptConfig {

    @Bean
    RedisScript<Long> beginProcessingScript() {
        return RedisScript.of(new ClassPathResource("lua/begin_processing.lua"), Long.class);
    }

    @Bean
    RedisScript<Long> markCreatedScript() {
        return RedisScript.of(new ClassPathResource("lua/mark_created.lua"), Long.class);
    }

    @Bean
    RedisScript<Long> compensateOrderScript() {
        return RedisScript.of(new ClassPathResource("lua/compensate_order.lua"), Long.class);
    }

    @Bean
    RedisScript<Long> releaseCancelledScript() {
        return RedisScript.of(new ClassPathResource("lua/release_cancelled.lua"), Long.class);
    }
}

