package com.canting.module.f1.dto;

import java.util.List;

/**
 * 登录出参（字段与前端 types/auth.ts 的 LoginResponse 一致）：
 * storeIds 为当前用户可访问门店（全局角色=全部门店；督导=区域门店；店长/厨师长/库管=授权门店）。
 */
public record LoginResponse(
        String token,
        Long userId,
        String displayName,
        String role,
        List<Long> storeIds,
        List<String> regionIds) {
}
