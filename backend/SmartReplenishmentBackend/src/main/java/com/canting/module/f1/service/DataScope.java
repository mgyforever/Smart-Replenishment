package com.canting.module.f1.service;

import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.common.security.CurrentUser;
import com.canting.common.security.CurrentUserHolder;

import java.util.Set;

/**
 * 数据范围与角色校验（F1 对外接口用；编码规范 §2.2）。
 * 规则：ADMIN/PLANNER/BUYER/FINANCE 为全局角色（全部门店）；其余角色只能访问
 * JWT 的 storeIds（督导=区域门店；店长/厨师长/库管=授权门店）。
 */
public final class DataScope {

    /** 可访问全部门店的全局角色。 */
    public static final Set<String> GLOBAL_ROLES = Set.of("ADMIN", "PLANNER", "BUYER", "FINANCE");

    /** 可维护主数据的角色。 */
    public static final Set<String> MASTER_WRITE_ROLES = Set.of("ADMIN", "PLANNER");

    /** 可查看/修正导入异常的角色；MANAGER 还要额外按本店数据范围校验。 */
    public static final Set<String> EXCEPTION_ROLES = Set.of("ADMIN", "PLANNER", "MANAGER");

    private DataScope() {
    }

    public static boolean isGlobal(String role) {
        return role != null && GLOBAL_ROLES.contains(role);
    }

    public static boolean canAccessStore(String role, java.util.List<Long> storeIds, Long storeId) {
        return isGlobal(role) || (storeId != null && storeIds != null && storeIds.contains(storeId));
    }

    /** 越权访问别家门店：HTTP 403 + code 40300（不得返回空列表蒙混）。 */
    public static void requireStore(Long storeId) {
        CurrentUser user = CurrentUserHolder.get();
        if (!canAccessStore(user.role(), user.storeIds(), storeId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问该门店数据");
        }
    }

    /** 账号与权限管理仅 ADMIN。 */
    public static void requireAdmin() {
        CurrentUser user = CurrentUserHolder.get();
        if (!"ADMIN".equals(user.role())) {
            throw new BizException(ErrorCode.FORBIDDEN, "仅管理员可访问用户列表");
        }
    }

    /** 主数据写接口仅 ADMIN/PLANNER。 */
    public static void requireMasterWrite() {
        CurrentUser user = CurrentUserHolder.get();
        if (!MASTER_WRITE_ROLES.contains(user.role())) {
            throw new BizException(ErrorCode.FORBIDDEN, "仅管理员或总部计划员可维护主数据");
        }
    }

    /** POS 导入/重导仅 ADMIN/PLANNER。 */
    public static void requireImport() {
        requireMasterWrite();
    }

    /** 导入异常清单/修正/丢弃：ADMIN、PLANNER、本店 MANAGER。 */
    public static void requireExceptionRole() {
        CurrentUser user = CurrentUserHolder.get();
        if (!EXCEPTION_ROLES.contains(user.role())) {
            throw new BizException(ErrorCode.FORBIDDEN, "当前角色无权处理导入异常");
        }
    }

    public static boolean isMasterWriter() {
        return MASTER_WRITE_ROLES.contains(CurrentUserHolder.get().role());
    }

    public static boolean isExceptionRole() {
        return EXCEPTION_ROLES.contains(CurrentUserHolder.get().role());
    }
}
