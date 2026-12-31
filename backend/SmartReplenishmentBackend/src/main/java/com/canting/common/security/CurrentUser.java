package com.canting.common.security;

import java.util.List;

/**
 * 当前登录用户（JWT claims 解析后的主体）。
 */
public record CurrentUser(Long userId, String role, List<Long> storeIds, List<String> regionIds) {

    public CurrentUser {
        storeIds = storeIds == null ? List.of() : List.copyOf(storeIds);
        regionIds = regionIds == null ? List.of() : List.copyOf(regionIds);
    }
}
