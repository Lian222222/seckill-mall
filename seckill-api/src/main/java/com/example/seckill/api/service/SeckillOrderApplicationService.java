package com.example.seckill.api.service;

import com.example.seckill.api.client.OrderClient;
import com.example.seckill.api.config.SeckillProperties;
import com.example.seckill.api.exception.SeckillException;
import com.example.seckill.api.security.AuthUser;
import com.example.seckill.common.SeckillState;
import com.example.seckill.common.api.ApiResponse;
import com.example.seckill.common.dto.OrderView;
import com.example.seckill.common.dto.SeckillAcceptedResponse;
import com.example.seckill.common.dto.SeckillOrderRequest;
import com.example.seckill.common.dto.SeckillOrderStatusResponse;
import com.example.seckill.common.dto.SeckillOrderSummaryResponse;
import com.example.seckill.common.dto.OrderLifecycleResponse;
import com.example.seckill.common.mq.SeckillOrderMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

@Service
public class SeckillOrderApplicationService {
    private static final Logger log = LoggerFactory.getLogger(SeckillOrderApplicationService.class);

    private final ReservationRedisService reservations;
    private final MessagePublisher publisher;
    private final OrderClient orderClient;
    private final ObjectMapper objectMapper;
    private final SeckillProperties properties;

    public SeckillOrderApplicationService(
            ReservationRedisService reservations,
            MessagePublisher publisher,
            OrderClient orderClient,
            ObjectMapper objectMapper,
            SeckillProperties properties
    ) {
        this.reservations = reservations;
        this.publisher = publisher;
        this.orderClient = orderClient;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public SeckillAcceptedResponse submit(SeckillOrderRequest request, AuthUser user) {
        SeckillOrderMessage message = new SeckillOrderMessage(
                request.requestId(),
                deterministicOrderNo(request.requestId()),
                user.id(),
                request.skuId(),
                request.quantity()
        );
        String fingerprint = user.id() + ":" + request.skuId() + ":" + request.quantity();
        ReservationResult reservation = reservations.reserve(
                request.requestId(),
                fingerprint,
                request.skuId(),
                user.id(),
                request.quantity(),
                toJson(message),
                System.currentTimeMillis()
        );

        return switch (reservation.code()) {
            case ReservationResult.RESERVED ->
                    deliver(message, reservation.remainingStock(), false);
            case ReservationResult.DUPLICATE ->
                    duplicate(message, reservation.detail(), reservation.remainingStock());
            case ReservationResult.SOLD_OUT ->
                    throw new SeckillException(HttpStatus.CONFLICT, "SOLD_OUT", "库存不足");
            case ReservationResult.LIMIT_EXCEEDED ->
                    throw new SeckillException(HttpStatus.CONFLICT, "LIMIT_EXCEEDED", "超过每人限购数量");
            case ReservationResult.IDEMPOTENCY_CONFLICT ->
                    throw new SeckillException(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT",
                            "同一个 requestId 不能用于不同的下单参数");
            default ->
                    throw new SeckillException(HttpStatus.SERVICE_UNAVAILABLE, "NOT_READY",
                            "秒杀缓存尚未初始化，请稍后重试");
        };
    }

    private SeckillAcceptedResponse duplicate(
            SeckillOrderMessage message,
            String state,
            long remainingStock
    ) {
        if (SeckillState.PENDING.equals(state)) {
            // 原请求可能刚预扣成功但还没投递；重复发送消息仍由消费端唯一键去重。
            return deliver(message, remainingStock, true);
        }
        return new SeckillAcceptedResponse(
                message.requestId(),
                SeckillState.FAILED.equals(state) ? null : message.orderNo(),
                state,
                remainingStock,
                true
        );
    }

    private SeckillAcceptedResponse deliver(
            SeckillOrderMessage message,
            long remainingStock,
            boolean duplicate
    ) {
        PublishOutcome outcome = publisher.publish(message);
        if (outcome == PublishOutcome.CONFIRMED) {
            reservations.removePending(message.requestId());
            return new SeckillAcceptedResponse(
                    message.requestId(),
                    message.orderNo(),
                    SeckillState.PENDING,
                    remainingStock,
                    duplicate
            );
        }
        if (outcome == PublishOutcome.UNKNOWN) {
            // Redis 中仍保留 payload 和 pending 记录；RecoveryJob 会继续重投。
            return new SeckillAcceptedResponse(
                    message.requestId(),
                    message.orderNo(),
                    SeckillState.PENDING,
                    remainingStock,
                    duplicate
            );
        }

        boolean compensated = reservations.compensate(
                message.requestId(),
                message.skuId(),
                message.userId(),
                message.quantity()
        );
        if (!compensated && SeckillState.ORDER_CREATED.equals(reservations.state(message.requestId()))) {
            // 极少数竞态：另一个重复请求已经成功落单，则保留成功结果。
            return new SeckillAcceptedResponse(
                    message.requestId(),
                    message.orderNo(),
                    SeckillState.ORDER_CREATED,
                    remainingStock,
                    true
            );
        }
        if (!compensated && SeckillState.PROCESSING.equals(reservations.state(message.requestId()))) {
            // 消费端已经开始处理，不能再回滚库存；由消费端和死信补偿继续推进最终状态。
            return new SeckillAcceptedResponse(
                    message.requestId(),
                    message.orderNo(),
                    SeckillState.PROCESSING,
                    remainingStock,
                    true
            );
        }
        throw new SeckillException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "MESSAGE_REJECTED",
                "消息未被队列确认，库存预扣已回滚，请使用新的 requestId 重试"
        );
    }

    public SeckillOrderStatusResponse query(String requestId, AuthUser user) {
        Long ownerId = reservations.ownerId(requestId);
        if (ownerId != null && ownerId != user.id()) {
            throw new SeckillException(HttpStatus.NOT_FOUND, "NOT_FOUND", "未找到该秒杀请求");
        }
        ApiResponse<OrderView> remote = findInOrderService(requestId);
        if (remote != null && remote.data() != null) {
            OrderView order = remote.data();
            if (order.userId() != user.id()) {
                throw new SeckillException(HttpStatus.NOT_FOUND, "NOT_FOUND", "未找到该秒杀请求");
            }
            return new SeckillOrderStatusResponse(
                    order.requestId(),
                    "CANCELLED".equals(order.status()) ? SeckillState.CANCELLED : SeckillState.ORDER_CREATED,
                    order.orderNo(),
                    order.userId(),
                    order.skuId(),
                    order.quantity(),
                    order.amount(),
                    order.status()
            );
        }

        String state = reservations.state(requestId);
        if (SeckillState.FAILED.equals(state)) {
            return new SeckillOrderStatusResponse(requestId, state, null, null, null, null, null, null);
        }
        if (SeckillState.PENDING.equals(state) || SeckillState.PROCESSING.equals(state)) {
            return new SeckillOrderStatusResponse(requestId, state, null, null, null, null, null, null);
        }
        if (SeckillState.ORDER_CREATED.equals(state)) {
            // 刚提交事务、Feign 又瞬时失败时，至少能返回已生成的结果。
            return new SeckillOrderStatusResponse(
                    requestId,
                    state,
                    reservations.resultOrderNo(requestId),
                    null,
                    null,
                    null,
                    null,
                    null
            );
        }
        throw new SeckillException(HttpStatus.NOT_FOUND, "NOT_FOUND", "未找到该秒杀请求");
    }

    public List<SeckillOrderSummaryResponse> listMyOrders(AuthUser user) {
        try {
            ApiResponse<List<OrderView>> response = orderClient.findByUserId(user.id());
            if (response == null || response.data() == null) {
                return List.of();
            }
            return response.data().stream()
                    .map(order -> new SeckillOrderSummaryResponse(
                            order.requestId(),
                            "CANCELLED".equals(order.status())
                                    ? SeckillState.CANCELLED
                                    : SeckillState.ORDER_CREATED,
                            order.orderNo(),
                            order.userId(),
                            order.skuId(),
                            order.quantity(),
                            order.amount(),
                            order.createdAt(),
                            order.status()
                    ))
                    .toList();
        } catch (Exception ex) {
            log.warn("Order list lookup failed for userId={}: {}", user.id(), ex.getMessage());
            throw new SeckillException(HttpStatus.SERVICE_UNAVAILABLE, "ORDER_SERVICE_UNAVAILABLE",
                    "订单服务暂时不可用，请稍后重试");
        }
    }

    public OrderLifecycleResponse cancelMyOrder(String requestId, AuthUser user) {
        try {
            return mapLifecycle(orderClient.cancel(requestId, user.id()));
        } catch (SeckillException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Order cancel failed requestId={}: {}", requestId, ex.getMessage());
            throw new SeckillException(HttpStatus.SERVICE_UNAVAILABLE, "ORDER_SERVICE_UNAVAILABLE",
                    "订单服务暂时不可用，请稍后重试");
        }
    }

    public OrderLifecycleResponse payMyOrder(String requestId, AuthUser user) {
        try {
            return mapLifecycle(orderClient.pay(requestId, user.id()));
        } catch (SeckillException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Order payment simulation failed requestId={}: {}", requestId, ex.getMessage());
            throw new SeckillException(HttpStatus.SERVICE_UNAVAILABLE, "ORDER_SERVICE_UNAVAILABLE",
                    "订单服务暂时不可用，请稍后重试");
        }
    }

    private OrderLifecycleResponse mapLifecycle(ApiResponse<OrderLifecycleResponse> response) {
        if (response == null) {
            throw new SeckillException(HttpStatus.SERVICE_UNAVAILABLE, "ORDER_SERVICE_UNAVAILABLE",
                    "订单服务暂时不可用，请稍后重试");
        }
        if (response.code() != 0) {
            HttpStatus status = HttpStatus.resolve(response.code());
            if (status == null) status = HttpStatus.BAD_REQUEST;
            throw new SeckillException(status, response.message(), lifecycleErrorMessage(response.message()));
        }
        return response.data();
    }

    private String lifecycleErrorMessage(String reason) {
        return switch (reason) {
            case "ORDER_ALREADY_PAID" -> "订单已经支付，不能取消";
            case "ORDER_ALREADY_CANCELLED" -> "订单已经取消，不能支付";
            case "ORDER_NOT_FOUND" -> "没有找到该订单";
            default -> "订单操作失败";
        };
    }

    public void retryPending() {
        long now = System.currentTimeMillis();
        long cutoff = now - properties.getPendingTimeoutMs();
        var dueIds = reservations.findDuePending(
                cutoff,
                properties.getRecoveryBatchSize()
        );
        for (String requestId : dueIds) {
            String payload = reservations.claimPending(requestId, cutoff, now);
            if (payload == null) {
                continue;
            }
            try {
                SeckillOrderMessage message = objectMapper.readValue(payload, SeckillOrderMessage.class);
                PublishOutcome outcome = publisher.publish(message);
                if (outcome == PublishOutcome.CONFIRMED) {
                    reservations.removePending(requestId);
                } else if (outcome == PublishOutcome.REJECTED) {
                    // 如果消费端已置为 PROCESSING，Lua 会拒绝补偿。
                    reservations.compensate(
                            message.requestId(),
                            message.skuId(),
                            message.userId(),
                            message.quantity()
                    );
                }
            } catch (Exception ex) {
                log.warn("Failed to recover pending requestId={}: {}", requestId, ex.getMessage());
            }
        }
    }

    private ApiResponse<OrderView> findInOrderService(String requestId) {
        try {
            return orderClient.findByRequestId(requestId);
        } catch (Exception ex) {
            log.debug("Order service lookup failed for requestId={}: {}", requestId, ex.getMessage());
            return null;
        }
    }

    private String toJson(SeckillOrderMessage message) {
        try {
            return objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法序列化秒杀消息", ex);
        }
    }

    static String deterministicOrderNo(String requestId) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(requestId.getBytes(StandardCharsets.UTF_8));
            return "SK" + HexFormat.of().formatHex(digest).substring(0, 24).toUpperCase();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}

