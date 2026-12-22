package com.example.seckill.api.service;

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
import java.math.BigDecimal;
import java.net.ServerSocket;

import static org.assertj.core.api.Assertions.assertThat;

class ReservationRedisServiceTest {
    private static RedisServer server;
    private static LettuceConnectionFactory connectionFactory;
    private static StringRedisTemplate redis;
    private static ReservationRedisService service;
    private static SkuQueryService skuQueryService;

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
        service = new ReservationRedisService(
                redis,
                RedisScript.of(new ClassPathResource("lua/reserve.lua"), String.class),
                RedisScript.of(new ClassPathResource("lua/compensate.lua"), Long.class),
                RedisScript.of(new ClassPathResource("lua/claim_pending.lua"), String.class)
        );
        skuQueryService = new SkuQueryService(redis);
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
        redis.opsForValue().set(SeckillKeys.stock(1001), "2");
        redis.opsForValue().set(SeckillKeys.perUserLimit(1001), "1");
        redis.opsForValue().set(SeckillKeys.productName(1001), "秒杀示例商品");
        redis.opsForValue().set(SeckillKeys.subtitle(1001), "示例副标题");
        redis.opsForValue().set(SeckillKeys.category(1001), "数码好物");
        redis.opsForValue().set(SeckillKeys.price(1001), "99.00");
        redis.opsForValue().set(SeckillKeys.originalPrice(1001), "129.00");
        redis.opsForValue().set(SeckillKeys.totalStock(1001), "10");
        redis.opsForValue().set(SeckillKeys.imageCode(1001), "audio");
        redis.opsForValue().set(SeckillKeys.accentColor(1001), "#ff6b4a");
        redis.opsForValue().set(SeckillKeys.tag(1001), "今日爆款");
        redis.opsForSet().add(SeckillKeys.products(), "1001");
    }

    @Test
    void skuQueryReturnsProductMetadataAndLiveRedisStock() {
        var sku = skuQueryService.findSku(1001);

        assertThat(sku.productName()).isEqualTo("秒杀示例商品");
        assertThat(sku.subtitle()).isEqualTo("示例副标题");
        assertThat(sku.category()).isEqualTo("数码好物");
        assertThat(sku.price()).isEqualByComparingTo(new BigDecimal("99.00"));
        assertThat(sku.originalPrice()).isEqualByComparingTo(new BigDecimal("129.00"));
        assertThat(sku.totalStock()).isEqualTo(10);
        assertThat(sku.remainingStock()).isEqualTo(2);
        assertThat(sku.perUserLimit()).isEqualTo(1);
        assertThat(sku.enabled()).isTrue();
        assertThat(sku.imageCode()).isEqualTo("audio");
        assertThat(skuQueryService.findAll()).hasSize(1);
    }

    @Test
    void luaAtomicallyHandlesStockLimitIdempotencyAndCompensation() {
        ReservationResult first = reserve("req-1", "1:1001:1", 1, 1, 1000);
        ReservationResult duplicate = reserve("req-1", "1:1001:1", 1, 1, 1001);
        ReservationResult conflict = reserve("req-1", "2:1001:1", 2, 1, 1002);
        ReservationResult limit = reserve("req-2", "1:1001:1", 1, 1, 1003);
        ReservationResult secondUser = reserve("req-2", "2:1001:1", 2, 1, 1004);
        ReservationResult soldOut = reserve("req-3", "3:1001:1", 3, 1, 1005);

        assertThat(first.code()).isZero();
        assertThat(first.remainingStock()).isEqualTo(1);
        assertThat(duplicate.code()).isEqualTo(ReservationResult.DUPLICATE);
        assertThat(duplicate.detail()).isEqualTo(SeckillState.PENDING);
        assertThat(duplicate.remainingStock()).isEqualTo(1);
        assertThat(conflict.code()).isEqualTo(ReservationResult.IDEMPOTENCY_CONFLICT);
        assertThat(limit.code()).isEqualTo(ReservationResult.LIMIT_EXCEEDED);
        assertThat(secondUser.code()).isZero();
        assertThat(secondUser.remainingStock()).isZero();
        assertThat(soldOut.code()).isEqualTo(ReservationResult.SOLD_OUT);
        assertThat(redis.opsForValue().get(SeckillKeys.stock(1001))).isEqualTo("0");

        assertThat(service.compensate("req-1", 1001, 1, 1)).isTrue();
        assertThat(service.compensate("req-1", 1001, 1, 1)).isFalse();
        assertThat(service.state("req-1")).isEqualTo(SeckillState.FAILED);
        assertThat(redis.opsForValue().get(SeckillKeys.stock(1001))).isEqualTo("1");

        ReservationResult retryWithNewId = reserve("req-3", "3:1001:1", 3, 1, 1006);
        assertThat(retryWithNewId.code()).isZero();
        assertThat(retryWithNewId.remainingStock()).isZero();
    }

    private ReservationResult reserve(
            String requestId,
            String fingerprint,
            long userId,
            int quantity,
            long now
    ) {
        return service.reserve(
                requestId,
                fingerprint,
                1001,
                userId,
                quantity,
                "{\"requestId\":\"" + requestId + "\"}",
                now
        );
    }
}

