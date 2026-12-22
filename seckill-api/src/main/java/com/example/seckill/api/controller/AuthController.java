package com.example.seckill.api.controller;

import com.example.seckill.api.security.AuthContext;
import com.example.seckill.api.security.AuthUser;
import com.example.seckill.api.service.AuthService;
import com.example.seckill.common.api.ApiResponse;
import com.example.seckill.common.dto.AuthResponse;
import com.example.seckill.common.dto.LoginRequest;
import com.example.seckill.common.dto.RegisterRequest;
import com.example.seckill.common.dto.UserProfile;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserProfile> me(
            @RequestAttribute(AuthContext.USER_ATTRIBUTE) AuthUser user
    ) {
        return ApiResponse.success(authService.findById(user.id()));
    }
}
