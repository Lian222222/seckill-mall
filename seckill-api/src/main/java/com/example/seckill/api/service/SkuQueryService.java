package com.example.seckill.api.service;

import com.example.seckill.api.exception.SeckillException;
import com.example.seckill.common.SeckillKeys;
import com.example.seckill.common.dto.SeckillSkuView;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class SkuQueryService {
    private final StringRedisTemplate redis;

    public SkuQueryService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public SeckillSkuView findSku(long skuId) {
        String name = value(SeckillKeys.productName(skuId));
        String subtitle = value(SeckillKeys.subtitle(skuId));
        String category = value(SeckillKeys.category(skuId));
        String price = value(SeckillKeys.price(skuId));
        String originalPrice = value(SeckillKeys.originalPrice(skuId));
        String totalStock = value(SeckillKeys.totalStock(skuId));
        String remainingStock = value(SeckillKeys.stock(skuId));
        String limit = value(SeckillKeys.perUserLimit(skuId));
        String imageCode = value(SeckillKeys.imageCode(skuId));
        String accentColor = value(SeckillKeys.accentColor(skuId));
        String tag = value(SeckillKeys.tag(skuId));
        if (name == null || subtitle == null || category == null || price == null || originalPrice == null
                || totalStock == null || remainingStock == null || limit == null
                || imageCode == null || accentColor == null || tag == null) {
            throw new SeckillException(HttpStatus.SERVICE_UNAVAILABLE, "NOT_READY",
                    "秒杀缓存尚未初始化，请确认 seckill-order 已启动");
        }
        int limitValue = Integer.parseInt(limit);
        return new SeckillSkuView(
                skuId,
                name,
                subtitle,
                category,
                new BigDecimal(price),
                new BigDecimal(originalPrice),
                Integer.parseInt(totalStock),
                Math.max(0, Long.parseLong(remainingStock)),
                Math.max(0, limitValue),
                limitValue > 0,
                imageCode,
                accentColor,
                tag
        );
    }

    public List<SeckillSkuView> findAll() {
        Set<String> skuIds = redis.opsForSet().members(SeckillKeys.products());
        if (skuIds == null || skuIds.isEmpty()) {
            throw new SeckillException(HttpStatus.SERVICE_UNAVAILABLE, "NOT_READY",
                    "没有可用的秒杀商品，请确认 seckill-order 已启动并完成初始化");
        }
        return skuIds.stream()
                .map(Long::parseLong)
                .sorted(Comparator.naturalOrder())
                .map(this::findSku)
                .toList();
    }

    private String value(String key) {
        return redis.opsForValue().get(key);
    }
}

