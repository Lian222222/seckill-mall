package com.example.seckill.api.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.seckill.api.config.AuthProperties;
import com.example.seckill.api.entity.UserEntity;
import com.example.seckill.api.entity.UserRoleEntity;
import com.example.seckill.api.exception.SeckillException;
import com.example.seckill.api.mapper.AuthMapper;
import com.example.seckill.api.mapper.UserRoleMapper;
import com.example.seckill.api.mapper.row.UserAccountRow;
import com.example.seckill.api.security.JwtService;
import com.example.seckill.common.dto.AuthResponse;
import com.example.seckill.common.dto.LoginRequest;
import com.example.seckill.common.dto.RegisterRequest;
import com.example.seckill.common.dto.UserProfile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AuthMapper authMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthProperties properties;

    public AuthService(
            AuthMapper authMapper,
            UserRoleMapper userRoleMapper,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthProperties properties
    ) {
        this.authMapper = authMapper;
        this.userRoleMapper = userRoleMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        String displayName = request.displayName() == null || request.displayName().isBlank()
                ? username
                : request.displayName().trim();

        Long exists = authMapper.selectCount(
                Wrappers.<UserEntity>lambdaQuery().eq(UserEntity::getUsername, username)
        );
        if (exists != null && exists > 0) {
            throw usernameTaken();
        }

        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(displayName);
        try {
            authMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            throw usernameTaken();
        }

        UserRoleEntity role = new UserRoleEntity();
        role.setUserId(user.getId());
        role.setRole("USER");
        userRoleMapper.insert(role);

        UserAccountRow account = authMapper.selectAccountById(user.getId());
        return authResponse(account.toProfile());
    }

    public AuthResponse login(LoginRequest request) {
        UserAccountRow account = authMapper.selectAccountByUsername(request.username().trim());
        if (account == null || !passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw invalidCredentials();
        }
        return authResponse(account.toProfile());
    }

    public UserProfile findById(long userId) {
        UserAccountRow account = authMapper.selectAccountById(userId);
        if (account == null) {
            throw new SeckillException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND", "用户不存在");
        }
        return account.toProfile();
    }

    private AuthResponse authResponse(UserProfile user) {
        return new AuthResponse(
                jwtService.createToken(user),
                properties.getExpirationSeconds(),
                user
        );
    }

    private SeckillException usernameTaken() {
        return new SeckillException(HttpStatus.CONFLICT, "USERNAME_TAKEN", "该用户名已经被注册");
    }

    private SeckillException invalidCredentials() {
        return new SeckillException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "用户名或密码不正确");
    }
}
