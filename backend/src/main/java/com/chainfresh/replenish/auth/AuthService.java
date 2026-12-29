package com.chainfresh.replenish.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chainfresh.replenish.common.BusinessException;
import com.chainfresh.replenish.security.AuthUser;
import com.chainfresh.replenish.security.JwtTokenService;
import com.chainfresh.replenish.security.Role;
import com.chainfresh.replenish.store.Store;
import com.chainfresh.replenish.store.StoreMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final StoreMapper storeMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokenService;

    public AuthService(UserMapper userMapper, StoreMapper storeMapper,
                       PasswordEncoder passwordEncoder, JwtTokenService tokenService) {
        this.userMapper = userMapper;
        this.storeMapper = storeMapper;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        String username = request.username() == null ? "" : request.username().trim();
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw BusinessException.forbidden("账号已停用，请联系总部管理员");
        }
        JwtTokenService.IssuedToken issued = tokenService.issue(user);
        return new AuthDtos.LoginResponse(issued.value(), issued.expiresAt(), toView(user));
    }

    public AuthDtos.UserView me(AuthUser principal) {
        User user = userMapper.selectById(principal.id());
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw BusinessException.unauthorized("账号不存在或已停用，请重新登录");
        }
        return toView(user);
    }

    private AuthDtos.UserView toView(User user) {
        String storeName = null;
        if (user.getStoreId() != null) {
            Store store = storeMapper.selectById(user.getStoreId());
            storeName = store == null ? null : store.getName();
        }
        return new AuthDtos.UserView(user.getId(), user.getUsername(), user.getDisplayName(), user.getRole(),
                Role.labelOf(user.getRole()), user.getStoreId(), storeName);
    }
}
