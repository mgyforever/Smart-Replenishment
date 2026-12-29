package com.chainfresh.replenish.auth;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "请输入用户名") String username,
            @NotBlank(message = "请输入密码") String password) {
    }

    public record UserView(Long id, String username, String displayName, String role, String roleLabel,
                           Long storeId, String storeName) {
    }

    public record LoginResponse(String token, Instant expiresAt, UserView user) {
    }
}
