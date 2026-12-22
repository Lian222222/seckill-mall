package com.example.seckill.api.controller;

import com.example.seckill.api.service.SkuQueryService;
import com.example.seckill.common.api.ApiResponse;
import com.example.seckill.common.dto.SeckillSkuView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seckill/products")
public class SeckillProductController {
    private final SkuQueryService skuQueryService;

    public SeckillProductController(SkuQueryService skuQueryService) {
        this.skuQueryService = skuQueryService;
    }

    @GetMapping("/{skuId}")
    public ApiResponse<SeckillSkuView> findSku(@PathVariable long skuId) {
        return ApiResponse.success(skuQueryService.findSku(skuId));
    }

    @GetMapping
    public ApiResponse<java.util.List<SeckillSkuView>> findAll() {
        return ApiResponse.success(skuQueryService.findAll());
    }
}
