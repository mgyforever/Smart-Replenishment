package com.canting.module.f1.dto;

import java.util.List;

/**
 * 当前登录用户信息（GET /api/v1/auth/me 出参，与前端 types/auth.ts 的 CurrentUser 一致）。
 */
public record UserProfileResponse(
        Long userId,
        String displayName,
        String role,
        List<Long> storeIds,
        List<String> regionIds) {
}
