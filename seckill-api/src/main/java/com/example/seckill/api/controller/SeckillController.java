package com.example.seckill.api.controller;

import com.example.seckill.api.service.SeckillOrderApplicationService;
import com.example.seckill.api.security.AuthContext;
import com.example.seckill.api.security.AuthUser;
import com.example.seckill.common.api.ApiResponse;
import com.example.seckill.common.dto.SeckillAcceptedResponse;
import com.example.seckill.common.dto.SeckillOrderRequest;
import com.example.seckill.common.dto.SeckillOrderStatusResponse;
import com.example.seckill.common.dto.SeckillOrderSummaryResponse;
import com.example.seckill.common.dto.OrderLifecycleResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/seckill/orders")
public class SeckillController {
    private final SeckillOrderApplicationService service;

    public SeckillController(SeckillOrderApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<SeckillAcceptedResponse> submit(
            @Valid @RequestBody SeckillOrderRequest request,
            @RequestAttribute(AuthContext.USER_ATTRIBUTE) AuthUser user
    ) {
        return ApiResponse.success(service.submit(request, user));
    }

    @GetMapping
    public ApiResponse<List<SeckillOrderSummaryResponse>> list(
            @RequestAttribute(AuthContext.USER_ATTRIBUTE) AuthUser user
    ) {
        return ApiResponse.success(service.listMyOrders(user));
    }

    @GetMapping("/{requestId}")
    public ApiResponse<SeckillOrderStatusResponse> query(
            @PathVariable String requestId,
            @RequestAttribute(AuthContext.USER_ATTRIBUTE) AuthUser user
    ) {
        return ApiResponse.success(service.query(requestId, user));
    }

    @PostMapping("/{requestId}/cancel")
    public ApiResponse<OrderLifecycleResponse> cancel(
            @PathVariable String requestId,
            @RequestAttribute(AuthContext.USER_ATTRIBUTE) AuthUser user
    ) {
        return ApiResponse.success(service.cancelMyOrder(requestId, user));
    }

    @PostMapping("/{requestId}/pay")
    public ApiResponse<OrderLifecycleResponse> pay(
            @PathVariable String requestId,
            @RequestAttribute(AuthContext.USER_ATTRIBUTE) AuthUser user
    ) {
        return ApiResponse.success(service.payMyOrder(requestId, user));
    }
}

