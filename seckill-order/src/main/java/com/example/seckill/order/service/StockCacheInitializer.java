package com.example.seckill.order.service;

import com.example.seckill.common.SeckillKeys;
import com.example.seckill.order.repository.CacheSkuRow;
import com.example.seckill.order.repository.OrderRepository;
import com.example.seckill.order.repository.UserOrderTotal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis 是热路径库存，MySQL 是持久化账本。启动时只在 key 不存在时灌入库存，
 * 已存在的 Redis 库存不会被重启覆盖；用户已购数量也从订单表恢复。
 */
@Component
public class StockCacheInitializer implements InitializingBean {
    private static final Logger log = LoggerFactory.getLogger(StockCacheInitializer.class);

    private final OrderRepository repository;
    private final StringRedisTemplate redis;

    public StockCacheInitializer(OrderRepository repository, StringRedisTemplate redis) {
        this.repository = repository;
        this.redis = redis;
    }

    @Override
    public void afterPropertiesSet() {
        for (CacheSkuRow sku : repository.findAllSkusForCache()) {
            redis.opsForValue().set(SeckillKeys.productName(sku.skuId()), sku.productName());
            redis.opsForValue().set(SeckillKeys.subtitle(sku.skuId()), sku.subtitle());
            redis.opsForValue().set(SeckillKeys.category(sku.skuId()), sku.category());
            redis.opsForValue().set(SeckillKeys.price(sku.skuId()), sku.price().toPlainString());
            redis.opsForValue().set(SeckillKeys.originalPrice(sku.skuId()), sku.originalPrice().toPlainString());
            redis.opsForValue().set(SeckillKeys.totalStock(sku.skuId()), String.valueOf(sku.totalStock()));
            redis.opsForValue().set(SeckillKeys.imageCode(sku.skuId()), sku.imageCode());
            redis.opsForValue().set(SeckillKeys.accentColor(sku.skuId()), sku.accentColor());
            redis.opsForValue().set(SeckillKeys.tag(sku.skuId()), sku.tag());
            redis.opsForSet().add(SeckillKeys.products(), String.valueOf(sku.skuId()));
            redis.opsForValue().set(
                    SeckillKeys.perUserLimit(sku.skuId()),
                    String.valueOf(sku.enabled() ? sku.perUserLimit() : -1)
            );
            redis.opsForValue().setIfAbsent(
                    SeckillKeys.stock(sku.skuId()),
                    String.valueOf(sku.availableStock())
            );
        }
        for (UserOrderTotal total : repository.findUserOrderTotals()) {
            redis.opsForValue().setIfAbsent(
                    SeckillKeys.userBought(total.skuId(), total.userId()),
                    String.valueOf(total.quantity())
            );
        }
        log.info("秒杀库存缓存初始化完成");
    }
}

