package com.canting.module.f1.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.common.security.CurrentUser;
import com.canting.common.security.CurrentUserHolder;
import com.canting.common.security.JwtService;
import com.canting.module.f1.dto.LoginRequest;
import com.canting.module.f1.dto.LoginResponse;
import com.canting.module.f1.dto.UserProfileResponse;
import com.canting.module.f1.entity.Store;
import com.canting.module.f1.entity.User;
import com.canting.module.f1.entity.UserRegion;
import com.canting.module.f1.entity.UserStore;
import com.canting.module.f1.mapper.StoreMapper;
import com.canting.module.f1.mapper.UserMapper;
import com.canting.module.f1.mapper.UserRegionMapper;
import com.canting.module.f1.mapper.UserStoreMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * 登录与当前用户（F1）：BCrypt 校验密码，签发 JWT（HS256，claims 见 JwtService）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final UserMapper userMapper;
    private final UserStoreMapper userStoreMapper;
    private final UserRegionMapper userRegionMapper;
    private final StoreMapper storeMapper;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    /**
     * 账号密码登录：失败一律返回 40100「用户名或密码错误」（不区分账号不存在/密码错），停用账号返回 40300。
     */
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse login(LoginRequest req) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.username().trim()));
        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已停用，请联系管理员");
        }

        List<String> regionIds = listRegionIds(user.getUserId());
        List<Long> storeIds = resolveStoreIds(user, regionIds);
        String token = jwtService.issue(user.getUserId(), user.getRole(), storeIds, regionIds);

        User touch = new User();
        touch.setUserId(user.getUserId());
        touch.setLastLoginAt(LocalDateTime.now(ZONE));
        userMapper.updateById(touch);

        log.info("用户登录成功 userId={} username={} role={} stores={}", user.getUserId(), user.getUsername(), user.getRole(), storeIds);
        return new LoginResponse(token, user.getUserId(), user.getDisplayName(), user.getRole(), storeIds, regionIds);
    }

    /**
     * 当前登录用户：身份取自 JWT claims，姓名/角色/状态取数据库实时值（停用则 40300）。
     */
    public UserProfileResponse me() {
        CurrentUser cu = CurrentUserHolder.get();
        User user = userMapper.selectById(cu.userId());
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "用户不存在，请重新登录");
        }
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已停用，请联系管理员");
        }
        return new UserProfileResponse(user.getUserId(), user.getDisplayName(), user.getRole(), cu.storeIds(), cu.regionIds());
    }

    private List<String> listRegionIds(Long userId) {
        return userRegionMapper.selectList(new LambdaQueryWrapper<UserRegion>()
                        .eq(UserRegion::getUserId, userId)
                        .orderByAsc(UserRegion::getUserRegionId))
                .stream().map(UserRegion::getRegionId).toList();
    }

    /**
     * JWT 里的可访问门店：全局角色=全部门店；督导=负责区域内的门店；其余=md_user_store 授权门店（没有则退回区域门店）。
     */
    private List<Long> resolveStoreIds(User user, List<String> regionIds) {
        if (DataScope.isGlobal(user.getRole())) {
            return storeMapper.selectList(new LambdaQueryWrapper<Store>().orderByAsc(Store::getStoreId))
                    .stream().map(Store::getStoreId).toList();
        }
        if ("SUPERVISOR".equals(user.getRole()) && !regionIds.isEmpty()) {
            return storeIdsByRegions(regionIds);
        }
        List<Long> storeIds = userStoreMapper.selectList(new LambdaQueryWrapper<UserStore>()
                        .eq(UserStore::getUserId, user.getUserId())
                        .orderByDesc(UserStore::getIsDefault)
                        .orderByAsc(UserStore::getUserStoreId))
                .stream().map(UserStore::getStoreId).toList();
        if (!storeIds.isEmpty()) {
            return storeIds;
        }
        return regionIds.isEmpty() ? List.of() : storeIdsByRegions(regionIds);
    }

    private List<Long> storeIdsByRegions(List<String> regionIds) {
        return storeMapper.selectList(new LambdaQueryWrapper<Store>()
                        .in(Store::getRegionId, regionIds)
                        .orderByAsc(Store::getStoreId))
                .stream().map(Store::getStoreId).toList();
    }
}
