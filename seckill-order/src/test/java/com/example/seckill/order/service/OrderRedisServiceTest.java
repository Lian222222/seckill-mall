package com.example.seckill.order.service;

import com.example.seckill.common.SeckillKeys;
import com.example.seckill.common.SeckillState;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import redis.embedded.RedisServer;

import java.io.IOException;
import java.net.ServerSocket;

import static org.assertj.core.api.Assertions.assertThat;

class OrderRedisServiceTest {
    private static RedisServer server;
    private static LettuceConnectionFactory connectionFactory;
    private static StringRedisTemplate redis;
    private static OrderRedisService service;

    @BeforeAll
    static void startRedis() throws IOException {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        server = RedisServer.newRedisServer().port(port).build();
        server.start();
        connectionFactory = new LettuceConnectionFactory("127.0.0.1", port);
        connectionFactory.afterPropertiesSet();
        redis = new StringRedisTemplate(connectionFactory);
        redis.afterPropertiesSet();
        service = new OrderRedisService(
                redis,
                RedisScript.of(new ClassPathResource("lua/begin_processing.lua"), Long.class),
                RedisScript.of(new ClassPathResource("lua/mark_created.lua"), Long.class),
                RedisScript.of(new ClassPathResource("lua/compensate_order.lua"), Long.class),
                RedisScript.of(new ClassPathResource("lua/release_cancelled.lua"), Long.class)
        );
    }

    @AfterAll
    static void stopRedis() throws IOException {
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
        if (server != null) {
            server.stop();
        }
    }

    @BeforeEach
    void reset() {
        redis.getConnectionFactory().getConnection().serverCommands().flushAll();
    }

    @Test
    void processingStatePreventsDoubleCompensationAndSupportsRedelivery() {
        seedReservation("req-1");

        assertThat(service.beginProcessing("req-1")).isEqualTo(1);
        assertThat(redis.opsForValue().get(SeckillKeys.request("req-1")))
                .isEqualTo(SeckillState.PROCESSING);
        assertThat(service.beginProcessing("req-1")).isEqualTo(1);
        assertThat(service.markCreated("req-1", "SK-1")).isEqualTo(1);
        assertThat(redis.opsForValue().get(SeckillKeys.request("req-1")))
                .isEqualTo(SeckillState.ORDER_CREATED);
        assertThat(redis.opsForValue().get(SeckillKeys.resultOrderNo("req-1"))).isEqualTo("SK-1");
        assertThat(redis.opsForValue().get(SeckillKeys.fingerprint("req-1"))).isEqualTo("fp");
        assertThat(service.beginProcessing("req-1")).isZero();

        seedReservation("req-2");
        assertThat(service.beginProcessing("req-2")).isEqualTo(1);
        assertThat(service.compensate("req-2", 1001, 2, 1)).isTrue();
        assertThat(service.compensate("req-2", 1001, 2, 1)).isFalse();
        assertThat(redis.opsForValue().get(SeckillKeys.request("req-2"))).isEqualTo(SeckillState.FAILED);
        assertThat(redis.opsForValue().get(SeckillKeys.stock(1001))).isEqualTo("2");
        assertThat(service.beginProcessing("req-2")).isEqualTo(-1);
    }

    @Test
    void cancelledOrderReleasesRedisStockOnlyOnce() {
        redis.opsForValue().set(SeckillKeys.request("req-cancel"), SeckillState.ORDER_CREATED);
        redis.opsForValue().set(SeckillKeys.stock(1001), "5");
        redis.opsForValue().set(SeckillKeys.userBought(1001, 9), "2");

        assertThat(service.releaseCancelled("req-cancel", "SK-CANCEL", 1001, 9, 2)).isEqualTo(1);
        assertThat(service.releaseCancelled("req-cancel", "SK-CANCEL", 1001, 9, 2)).isZero();
        assertThat(redis.opsForValue().get(SeckillKeys.stock(1001))).isEqualTo("7");
        assertThat(redis.opsForValue().get(SeckillKeys.userBought(1001, 9))).isNull();
        assertThat(redis.opsForValue().get(SeckillKeys.request("req-cancel"))).isEqualTo(SeckillState.CANCELLED);
    }

    private void seedReservation(String requestId) {
        redis.opsForValue().set(SeckillKeys.request(requestId), SeckillState.PENDING);
        redis.opsForValue().set(SeckillKeys.payload(requestId), "{}");
        redis.opsForValue().set(SeckillKeys.fingerprint(requestId), "fp");
        redis.opsForValue().set(SeckillKeys.stock(1001), "1");
        redis.opsForValue().set(SeckillKeys.userBought(1001, 2), "1");
        redis.opsForZSet().add(SeckillKeys.pending(), requestId, 1);
    }
}
