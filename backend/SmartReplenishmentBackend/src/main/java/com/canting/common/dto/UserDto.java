package com.canting.common.dto;

import java.util.List;

/**
 * 用户（F1 门面 DTO，不含 passwordHash）：storeIds 为可访问门店，regionIds 为负责区域（督导）。
 */
public record UserDto(
        Long userId,
        String username,
        String displayName,
        String role,
        String status,
        List<Long> storeIds,
        List<String> regionIds) {
}
