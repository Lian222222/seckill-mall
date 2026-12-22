package com.example.seckill.api.client;

import com.example.seckill.common.api.ApiResponse;
import com.example.seckill.common.dto.OrderView;
import com.example.seckill.common.dto.OrderLifecycleResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

/**
 * 服务名来自 Nacos；OpenFeign + LoadBalancer 会解析到某个 seckill-order 实例。
 */
@FeignClient(name = "seckill-order", path = "/internal/orders")
public interface OrderClient {

    @GetMapping("/{requestId}")
    ApiResponse<OrderView> findByRequestId(@PathVariable("requestId") String requestId);

    @GetMapping
    ApiResponse<List<OrderView>> findByUserId(@RequestParam("userId") long userId);

    @PostMapping("/{requestId}/cancel")
    ApiResponse<OrderLifecycleResponse> cancel(
            @PathVariable("requestId") String requestId,
            @RequestParam("userId") long userId
    );

    @PostMapping("/{requestId}/pay")
    ApiResponse<OrderLifecycleResponse> pay(
            @PathVariable("requestId") String requestId,
            @RequestParam("userId") long userId
    );
}

