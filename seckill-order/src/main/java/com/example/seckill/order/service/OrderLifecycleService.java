package com.example.seckill.order.service;

import com.example.seckill.order.repository.OrderRepository;
import com.example.seckill.order.repository.StoredOrder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderLifecycleService {
    private final OrderRepository repository;

    public OrderLifecycleService(OrderRepository repository) {
        this.repository = repository;
    }

    @Transactional(rollbackFor = Exception.class)
    public LifecycleOutcome cancel(String requestId, Long expectedUserId) {
        StoredOrder order = repository.findByRequestIdForUpdate(requestId).orElse(null);
        if (order == null || (expectedUserId != null && order.userId() != expectedUserId)) {
            return LifecycleOutcome.failure(404, "ORDER_NOT_FOUND");
        }
        if ("CANCELLED".equals(order.status())) {
            return LifecycleOutcome.success("CANCELLED");
        }
        if ("PAID".equals(order.status())) {
            return LifecycleOutcome.failure(409, "ORDER_ALREADY_PAID");
        }

        int cancelled = repository.cancelOrder(requestId, order.userId());
        if (cancelled != 1) {
            throw new IllegalStateException("订单状态更新失败");
        }
        int restored = repository.restoreReservedStock(order.skuId(), order.quantity());
        if (restored != 1) {
            throw new IllegalStateException("数据库预扣库存不足，无法取消订单");
        }
        repository.insertLifecycleLedger(
                order.requestId(),
                order.orderNo(),
                order.skuId(),
                order.userId(),
                order.quantity(),
                order.quantity(),
                "ORDER_CANCEL"
        );
        repository.insertCancelReleaseTask(
                order.requestId(),
                order.orderNo(),
                order.skuId(),
                order.userId(),
                order.quantity()
        );
        return LifecycleOutcome.success("CANCELLED");
    }

    @Transactional(rollbackFor = Exception.class)
    public LifecycleOutcome pay(String requestId, long expectedUserId) {
        StoredOrder order = repository.findByRequestIdForUpdate(requestId).orElse(null);
        if (order == null || order.userId() != expectedUserId) {
            return LifecycleOutcome.failure(404, "ORDER_NOT_FOUND");
        }
        if ("PAID".equals(order.status())) {
            return LifecycleOutcome.success("PAID");
        }
        if ("CANCELLED".equals(order.status())) {
            return LifecycleOutcome.failure(409, "ORDER_ALREADY_CANCELLED");
        }

        int paid = repository.payOrder(requestId);
        if (paid != 1) {
            throw new IllegalStateException("订单支付状态更新失败");
        }
        int settled = repository.settleReservedStock(order.skuId(), order.quantity());
        if (settled != 1) {
            throw new IllegalStateException("数据库预扣库存不足，无法完成支付结算");
        }
        repository.insertLifecycleLedger(
                order.requestId(),
                order.orderNo(),
                order.skuId(),
                order.userId(),
                order.quantity(),
                0,
                "PAYMENT_SETTLE"
        );
        return LifecycleOutcome.success("PAID");
    }
}

