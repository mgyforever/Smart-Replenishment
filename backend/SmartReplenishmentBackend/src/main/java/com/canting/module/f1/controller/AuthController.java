package com.canting.module.f1.controller;

import com.canting.common.web.Result;
import com.canting.module.f1.dto.LoginRequest;
import com.canting.module.f1.dto.LoginResponse;
import com.canting.module.f1.dto.UserProfileResponse;
import com.canting.module.f1.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口（F1）：登录、当前用户。
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "F1 主数据与账号", description = "登录与当前用户")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "登录", description = "用户名+密码登录，返回 JWT 与可访问门店铺；失败 40100")
    public Result<LoginResponse> login(@RequestBody @Valid LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    @GetMapping("/me")
    @Operation(summary = "当前登录用户", description = "返回 userId、displayName、role、storeIds、regionIds")
    public Result<UserProfileResponse> me() {
        return Result.ok(authService.me());
    }
}
