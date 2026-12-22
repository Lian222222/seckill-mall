package com.example.seckill.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 24)
        String username,

        @NotBlank @Size(max = 64)
        String password
) {
}

