package com.chainfresh.replenish.security;

import com.chainfresh.replenish.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static AuthUser require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthUser user) {
            return user;
        }
        throw BusinessException.unauthorized("请先登录");
    }

    public static boolean hasRole(AuthUser user, Role... roles) {
        for (Role role : roles) {
            if (role.name().equals(user.role())) {
                return true;
            }
        }
        return false;
    }
}
