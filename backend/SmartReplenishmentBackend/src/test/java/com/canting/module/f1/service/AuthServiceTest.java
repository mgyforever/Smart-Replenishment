package com.canting.module.f1.service;

import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.common.security.JwtService;
import com.canting.module.f1.dto.LoginRequest;
import com.canting.module.f1.dto.LoginResponse;
import com.canting.module.f1.entity.User;
import com.canting.module.f1.entity.UserStore;
import com.canting.module.f1.mapper.StoreMapper;
import com.canting.module.f1.mapper.UserMapper;
import com.canting.module.f1.mapper.UserRegionMapper;
import com.canting.module.f1.mapper.UserStoreMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AuthService 单元测试（Mockito，不依赖数据库）。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private UserStoreMapper userStoreMapper;
    @Mock
    private UserRegionMapper userRegionMapper;
    @Mock
    private StoreMapper storeMapper;
    @Mock
    private JwtService jwtService;
    @Mock
    private PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userMapper, userStoreMapper, userRegionMapper, storeMapper,
                jwtService, passwordEncoder);
    }

    private static User manager() {
        User u = new User();
        u.setUserId(12L);
        u.setUsername("manager");
        u.setPasswordHash("hash");
        u.setDisplayName("张伟");
        u.setRole("MANAGER");
        u.setStatus("ENABLED");
        return u;
    }

    @Test
    void loginSuccessIssuesTokenWithAuthorizedStore() {
        when(userMapper.selectOne(any())).thenReturn(manager());
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);
        when(userRegionMapper.selectList(any())).thenReturn(List.of());
        UserStore userStore = new UserStore();
        userStore.setUserId(12L);
        userStore.setStoreId(1L);
        userStore.setIsDefault(true);
        when(userStoreMapper.selectList(any())).thenReturn(List.of(userStore));
        when(jwtService.issue(eq(12L), eq("MANAGER"), eq(List.of(1L)), anyList())).thenReturn("tk-1");

        LoginResponse res = authService.login(new LoginRequest("manager", "123456"));

        assertEquals("tk-1", res.token());
        assertEquals(12L, res.userId());
        assertEquals("张伟", res.displayName());
        assertEquals("MANAGER", res.role());
        assertEquals(List.of(1L), res.storeIds());
        verify(userMapper).updateById(any(User.class));
    }

    @Test
    void loginWrongPasswordThrows40100() {
        when(userMapper.selectOne(any())).thenReturn(manager());
        when(passwordEncoder.matches("bad", "hash")).thenReturn(false);

        BizException ex = assertThrows(BizException.class, () -> authService.login(new LoginRequest("manager", "bad")));

        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
        verify(jwtService, never()).issue(any(), anyString(), anyList(), anyList());
    }

    @Test
    void loginDisabledAccountThrows40300() {
        User disabled = manager();
        disabled.setStatus("DISABLED");
        when(userMapper.selectOne(any())).thenReturn(disabled);
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);

        BizException ex = assertThrows(BizException.class, () -> authService.login(new LoginRequest("manager", "123456")));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    void loginUnknownUserThrows40100() {
        when(userMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> authService.login(new LoginRequest("nobody", "123456")));

        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }
}
