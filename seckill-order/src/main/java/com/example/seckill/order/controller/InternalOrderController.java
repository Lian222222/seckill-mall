package com.example.seckill.order.controller;

import com.example.seckill.common.api.ApiResponse;
import com.example.seckill.common.dto.OrderView;
import com.example.seckill.common.dto.OrderLifecycleResponse;
import com.example.seckill.order.repository.OrderRepository;
import com.example.seckill.order.service.LifecycleOutcome;
import com.example.seckill.order.service.OrderLifecycleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/orders")
public class InternalOrderController {
    private final OrderRepository repository;
    private final OrderLifecycleService lifecycleService;

    public InternalOrderController(OrderRepository repository, OrderLifecycleService lifecycleService) {
        this.repository = repository;
        this.lifecycleService = lifecycleService;
    }

    @GetMapping("/{requestId}")
    public ApiResponse<OrderView> findByRequestId(@PathVariable String requestId) {
        return repository.findViewByRequestId(requestId)
                .map(ApiResponse::success)
                .orElseGet(() -> ApiResponse.failure(404, "NOT_FOUND"));
    }

    @GetMapping
    public ApiResponse<List<OrderView>> findByUserId(@RequestParam long userId) {
        return ApiResponse.success(repository.findViewsByUserId(userId, 50));
    }

    @PostMapping("/{requestId}/cancel")
    public ApiResponse<OrderLifecycleResponse> cancel(
            @PathVariable String requestId,
            @RequestParam long userId
    ) {
        LifecycleOutcome outcome = lifecycleService.cancel(requestId, userId);
        if (outcome.code() != 0) {
            return ApiResponse.failure(outcome.code(), outcome.message());
        }
        return ApiResponse.success(new OrderLifecycleResponse(requestId, outcome.orderStatus()));
    }

    @PostMapping("/{requestId}/pay")
    public ApiResponse<OrderLifecycleResponse> pay(
            @PathVariable String requestId,
            @RequestParam long userId
    ) {
        LifecycleOutcome outcome = lifecycleService.pay(requestId, userId);
        if (outcome.code() != 0) {
            return ApiResponse.failure(outcome.code(), outcome.message());
        }
        return ApiResponse.success(new OrderLifecycleResponse(requestId, outcome.orderStatus()));
    }
}

