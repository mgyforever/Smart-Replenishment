package com.canting.common.security;

import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 取当前登录用户：业务代码调用 CurrentUserHolder.get()。
 */
public final class CurrentUserHolder {

    private CurrentUserHolder() {
    }

    public static CurrentUser get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CurrentUser user) {
            return user;
        }
        throw new BizException(ErrorCode.UNAUTHORIZED);
    }
}
