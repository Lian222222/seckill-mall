package com.example.seckill.api.service;

import com.example.seckill.api.entity.SeckillSkuEntity;
import com.example.seckill.api.exception.SeckillException;
import com.example.seckill.api.mapper.AdminSkuMapper;
import com.example.seckill.common.SeckillKeys;
import com.example.seckill.common.dto.SeckillSkuView;
import com.example.seckill.common.dto.UpdateSkuRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AdminSkuService {
    private final AdminSkuMapper adminSkuMapper;
    private final StringRedisTemplate redis;
    private final SkuQueryService skuQueryService;

    public AdminSkuService(
            AdminSkuMapper adminSkuMapper,
            StringRedisTemplate redis,
            SkuQueryService skuQueryService
    ) {
        this.adminSkuMapper = adminSkuMapper;
        this.redis = redis;
        this.skuQueryService = skuQueryService;
    }

    public List<SeckillSkuView> list() {
        return skuQueryService.findAll().stream()
                .map(view -> withConfiguredLimit(view, configuredLimit(view.skuId())))
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public SeckillSkuView update(long skuId, UpdateSkuRequest request) {
        SeckillSkuEntity current = adminSkuMapper.selectForUpdate(skuId);
        if (current == null) {
            throw new SeckillException(HttpStatus.NOT_FOUND, "SKU_NOT_FOUND", "商品不存在");
        }
        BigDecimal price = request.price() == null ? current.getPrice() : request.price();
        int limit = request.perUserLimit() == null ? current.getPerUserLimit() : request.perUserLimit();
        boolean enabled = request.enabled() == null ? Boolean.TRUE.equals(current.getEnabled()) : request.enabled();
        int addStock = request.addStock() == null ? 0 : request.addStock();

        if (addStock > 0) {
            Boolean stockCacheExists = redis.hasKey(SeckillKeys.stock(skuId));
            if (!Boolean.TRUE.equals(stockCacheExists)) {
                throw new SeckillException(HttpStatus.SERVICE_UNAVAILABLE, "NOT_READY", "Redis 库存尚未初始化");
            }
            adminSkuMapper.updateWithRestock(skuId, price, limit, enabled, addStock);
            redis.opsForValue().increment(SeckillKeys.stock(skuId), addStock);
            redis.opsForValue().increment(SeckillKeys.totalStock(skuId), addStock);
        } else {
            adminSkuMapper.updateConfiguration(skuId, price, limit, enabled);
        }
        redis.opsForValue().set(SeckillKeys.price(skuId), price.toPlainString());
        redis.opsForValue().set(SeckillKeys.perUserLimit(skuId), String.valueOf(enabled ? limit : -1));
        return withConfiguredLimit(skuQueryService.findSku(skuId), limit);
    }

    private int configuredLimit(long skuId) {
        Integer value = adminSkuMapper.selectConfiguredLimit(skuId);
        return value == null ? 0 : value;
    }

    private SeckillSkuView withConfiguredLimit(SeckillSkuView view, int configuredLimit) {
        return new SeckillSkuView(
                view.skuId(),
                view.productName(),
                view.subtitle(),
                view.category(),
                view.price(),
                view.originalPrice(),
                view.totalStock(),
                view.remainingStock(),
                configuredLimit,
                view.enabled(),
                view.imageCode(),
                view.accentColor(),
                view.tag()
        );
    }
}
