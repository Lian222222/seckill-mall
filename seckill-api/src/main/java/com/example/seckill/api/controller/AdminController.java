package com.example.seckill.api.controller;

import com.example.seckill.api.exception.SeckillException;
import com.example.seckill.api.security.AuthContext;
import com.example.seckill.api.security.AuthUser;
import com.example.seckill.api.service.AdminSkuService;
import com.example.seckill.common.api.ApiResponse;
import com.example.seckill.common.dto.SeckillSkuView;
import com.example.seckill.common.dto.UpdateSkuRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/skus")
public class AdminController {
    private final AdminSkuService adminSkuService;

    public AdminController(AdminSkuService adminSkuService) {
        this.adminSkuService = adminSkuService;
    }

    @GetMapping
    public ApiResponse<List<SeckillSkuView>> list(
            @RequestAttribute(AuthContext.USER_ATTRIBUTE) AuthUser user
    ) {
        requireAdmin(user);
        return ApiResponse.success(adminSkuService.list());
    }

    @PutMapping("/{skuId}")
    public ApiResponse<SeckillSkuView> update(
            @PathVariable long skuId,
            @Valid @RequestBody UpdateSkuRequest request,
            @RequestAttribute(AuthContext.USER_ATTRIBUTE) AuthUser user
    ) {
        requireAdmin(user);
        return ApiResponse.success(adminSkuService.update(skuId, request));
    }

    private void requireAdmin(AuthUser user) {
        if (!user.isAdmin()) {
            throw new SeckillException(HttpStatus.FORBIDDEN, "FORBIDDEN", "仅管理员可以访问商品管理");
        }
    }
}
