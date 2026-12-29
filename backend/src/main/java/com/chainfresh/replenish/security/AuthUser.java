package com.chainfresh.replenish.security;

/**
 * 认证主体。每次请求只从 JWT 读取用户名，再回查数据库获取最新角色和启用状态。
 */
public record AuthUser(Long id, String username, String displayName, String role, Long storeId) {
}
