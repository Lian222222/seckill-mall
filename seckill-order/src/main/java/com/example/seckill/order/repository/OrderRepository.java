package com.example.seckill.order.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.seckill.common.dto.OrderView;
import com.example.seckill.order.entity.OrderCacheTaskEntity;
import com.example.seckill.order.entity.SeckillOrderEntity;
import com.example.seckill.order.entity.StockLedgerEntity;
import com.example.seckill.order.mapper.OrderCacheTaskMapper;
import com.example.seckill.order.mapper.SeckillOrderMapper;
import com.example.seckill.order.mapper.SeckillSkuMapper;
import com.example.seckill.order.mapper.StockLedgerMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * MyBatis-Plus 数据访问门面：
 * 普通查询和插入使用 BaseMapper/LambdaQuery，关键并发 SQL 使用自定义 Mapper。
 */
@Repository
public class OrderRepository {
    private final SeckillOrderMapper orderMapper;
    private final SeckillSkuMapper skuMapper;
    private final StockLedgerMapper ledgerMapper;
    private final OrderCacheTaskMapper cacheTaskMapper;

    public OrderRepository(
            SeckillOrderMapper orderMapper,
            SeckillSkuMapper skuMapper,
            StockLedgerMapper ledgerMapper,
            OrderCacheTaskMapper cacheTaskMapper
    ) {
        this.orderMapper = orderMapper;
        this.skuMapper = skuMapper;
        this.ledgerMapper = ledgerMapper;
        this.cacheTaskMapper = cacheTaskMapper;
    }

    public Optional<StoredOrder> findByRequestId(String requestId) {
        SeckillOrderEntity order = orderMapper.selectOne(
                Wrappers.<SeckillOrderEntity>lambdaQuery()
                        .eq(SeckillOrderEntity::getRequestId, requestId)
        );
        return Optional.ofNullable(order).map(this::toStoredOrder);
    }

    /**
     * 当前读（FOR UPDATE），能看到等待 SKU 锁期间其他事务刚提交的订单。
     */
    public Optional<StoredOrder> findByRequestIdForUpdate(String requestId) {
        return Optional.ofNullable(orderMapper.selectStoredForUpdate(requestId));
    }

    public Optional<OrderView> findViewByRequestId(String requestId) {
        return Optional.ofNullable(orderMapper.selectOrderViewById(requestId));
    }

    public Optional<SkuRow> lockSku(long skuId) {
        return Optional.ofNullable(skuMapper.selectSkuForUpdate(skuId));
    }

    /**
     * 使用锁定读，避免 REPEATABLE READ 下漏掉等锁期间刚提交的订单。
     */
    public long sumCreatedQuantityForUpdate(long skuId, long userId) {
        return orderMapper.selectCreatedQuantitiesForUpdate(skuId, userId).stream()
                .mapToLong(Integer::longValue)
                .sum();
    }

    /**
     * BaseMapper.insert 使用 request_id 唯一键作为最后一道幂等防线。
     */
    public int insertOrder(
            String orderNo,
            String requestId,
            long userId,
            long skuId,
            int quantity,
            BigDecimal amount
    ) {
        SeckillOrderEntity order = new SeckillOrderEntity();
        order.setOrderNo(orderNo);
        order.setRequestId(requestId);
        order.setUserId(userId);
        order.setSkuId(skuId);
        order.setQuantity(quantity);
        order.setAmount(amount);
        order.setStatus("CREATED");
        return orderMapper.insert(order);
    }

    /**
     * WHERE available_stock >= ? 是数据库层最后一道防超卖条件。
     */
    public int deductStock(long skuId, int quantity) {
        return skuMapper.deductStock(skuId, quantity);
    }

    public void insertLedger(
            String requestId,
            String orderNo,
            long skuId,
            long userId,
            int quantity
    ) {
        insertLifecycleLedger(requestId, orderNo, skuId, userId, quantity, -quantity, "ORDER_CREATE");
    }

    public List<CacheSkuRow> findAllSkusForCache() {
        return skuMapper.selectAllForCache();
    }

    public List<OrderView> findViewsByUserId(long userId, int limit) {
        return orderMapper.selectOrderViewsByUserId(userId, limit);
    }

    public List<String> findExpiredCreatedRequestIds(LocalDateTime cutoff, int limit) {
        return orderMapper.selectExpiredCreatedRequestIds(cutoff, limit);
    }

    public int cancelOrder(String requestId, long userId) {
        return orderMapper.cancelOrder(requestId, userId);
    }

    public int payOrder(String requestId) {
        return orderMapper.payOrder(requestId);
    }

    public int restoreReservedStock(long skuId, int quantity) {
        return skuMapper.restoreReservedStock(skuId, quantity);
    }

    public int settleReservedStock(long skuId, int quantity) {
        return skuMapper.settleReservedStock(skuId, quantity);
    }

    public void insertLifecycleLedger(
            String requestId,
            String orderNo,
            long skuId,
            long userId,
            int quantity,
            int stockChange,
            String bizType
    ) {
        StockLedgerEntity ledger = new StockLedgerEntity();
        ledger.setRequestId(requestId);
        ledger.setOrderNo(orderNo);
        ledger.setSkuId(skuId);
        ledger.setUserId(userId);
        ledger.setQuantity(quantity);
        ledger.setStockChange(stockChange);
        ledger.setBizType(bizType);
        ledgerMapper.insert(ledger);
    }

    public void insertCancelReleaseTask(
            String requestId,
            String orderNo,
            long skuId,
            long userId,
            int quantity
    ) {
        OrderCacheTaskEntity task = new OrderCacheTaskEntity();
        task.setTaskType("CANCEL_RELEASE");
        task.setRequestId(requestId);
        task.setOrderNo(orderNo);
        task.setSkuId(skuId);
        task.setUserId(userId);
        task.setQuantity(quantity);
        task.setStatus("PENDING");
        task.setRetryCount(0);
        cacheTaskMapper.insert(task);
    }

    public List<CancelCacheTask> findPendingCancelTasks(int limit) {
        return cacheTaskMapper.selectPendingCancelTasks(limit);
    }

    public void markCancelTaskDone(long taskId) {
        cacheTaskMapper.markDone(taskId);
    }

    public void incrementCancelTaskRetry(long taskId) {
        cacheTaskMapper.incrementRetry(taskId);
    }

    public List<UserOrderTotal> findUserOrderTotals() {
        return orderMapper.selectUserOrderTotals();
    }

    private StoredOrder toStoredOrder(SeckillOrderEntity order) {
        return new StoredOrder(
                order.getOrderNo(),
                order.getRequestId(),
                order.getUserId(),
                order.getSkuId(),
                order.getQuantity(),
                order.getAmount(),
                order.getStatus()
        );
    }
}
