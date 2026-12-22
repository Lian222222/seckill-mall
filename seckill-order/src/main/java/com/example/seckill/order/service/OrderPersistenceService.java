package com.example.seckill.order.service;

import com.example.seckill.common.mq.SeckillOrderMessage;
import com.example.seckill.order.repository.OrderRepository;
import com.example.seckill.order.repository.SkuRow;
import com.example.seckill.order.repository.StoredOrder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * 一个本地事务同时完成：订单、库存、流水。
 * 任一步失败都整体回滚，消息未被 ACK 时由 RabbitMQ 重投。
 */
@Service
public class OrderPersistenceService {
    private final OrderRepository repository;

    public OrderPersistenceService(OrderRepository repository) {
        this.repository = repository;
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderResult createOrGet(SeckillOrderMessage message) {
        Optional<StoredOrder> existing = repository.findByRequestId(message.requestId());
        if (existing.isPresent()) {
            return new OrderResult(existing.get().orderNo(), true);
        }

        // 锁定 SKU 行：同一 SKU 的持久化写入串行，限购汇总检查不会被并发穿透。
        SkuRow sku = repository.lockSku(message.skuId())
                .orElseThrow(() -> new IllegalStateException("SKU 不存在: " + message.skuId()));
        // 拿到 SKU 行锁后再次查重，覆盖“等待锁期间另一消费者已提交”的竞态。
        existing = repository.findByRequestIdForUpdate(message.requestId());
        if (existing.isPresent()) {
            return new OrderResult(existing.get().orderNo(), true);
        }
        if (!sku.enabled()) {
            throw new IllegalStateException("SKU 已停售: " + message.skuId());
        }
        if (message.quantity() > sku.perUserLimit()) {
            throw new IllegalStateException("单次购买数量超过限购");
        }
        long bought = repository.sumCreatedQuantityForUpdate(message.skuId(), message.userId());
        if (bought + message.quantity() > sku.perUserLimit()) {
            throw new IllegalStateException("数据库限购校验失败");
        }

        BigDecimal amount = sku.price().multiply(BigDecimal.valueOf(message.quantity()));
        repository.insertOrder(
                message.orderNo(),
                message.requestId(),
                message.userId(),
                message.skuId(),
                message.quantity(),
                amount
        );
        int updated = repository.deductStock(message.skuId(), message.quantity());
        if (updated != 1) {
            // 抛出后上面的订单 INSERT 也会在同一事务中回滚。
            throw new IllegalStateException("数据库库存不足或 SKU 已停售，拒绝落单");
        }
        repository.insertLedger(
                message.requestId(),
                message.orderNo(),
                message.skuId(),
                message.userId(),
                message.quantity()
        );
        return new OrderResult(message.orderNo(), false);
    }
}

