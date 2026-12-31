package com.canting.module.f2.service;

import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.common.security.CurrentUser;
import com.canting.common.security.CurrentUserHolder;

import java.util.List;
import java.util.Set;

/**
 * F2 接口的角色与门店数据范围校验（编码规范 §2.2 / §2.3）。
 */
public final class AccessGuard {

    /** 补货建议 查看：ADMIN、PLANNER、SUPERVISOR、MANAGER、CHEF。 */
    public static final Set<String> VIEW_SUGGESTION = Set.of("ADMIN", "PLANNER", "SUPERVISOR", "MANAGER", "CHEF");
    /** 补货建议 手动重算。 */
    public static final Set<String> RECALCULATE = Set.of("ADMIN", "PLANNER", "SUPERVISOR", "MANAGER");
    /** 补货参数 查看（SUPERVISOR/MANAGER 只读）。 */
    public static final Set<String> VIEW_PARAM = Set.of("ADMIN", "PLANNER", "SUPERVISOR", "MANAGER");
    /** 补货参数 修改。 */
    public static final Set<String> EDIT_PARAM = Set.of("ADMIN", "PLANNER");
    /** 回测查看 / 发起：管理员 + 总部计划员。 */
    public static final Set<String> BACKTEST = Set.of("ADMIN", "PLANNER");

    private static final Set<String> GLOBAL_ROLES = Set.of("ADMIN", "PLANNER", "BUYER", "FINANCE");

    private AccessGuard() {
    }

    public static CurrentUser requireRole(Set<String> roles, String action) {
        CurrentUser user = CurrentUserHolder.get();
        if (user.role() == null || !roles.contains(user.role())) {
            throw new BizException(ErrorCode.FORBIDDEN, "当前角色无权" + action);
        }
        return user;
    }

    public static void requireStore(Long storeId) {
        CurrentUser user = CurrentUserHolder.get();
        if (GLOBAL_ROLES.contains(user.role())) {
            return;
        }
        List<Long> storeIds = user.storeIds();
        if (storeId == null || storeIds == null || !storeIds.contains(storeId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问该门店数据");
        }
    }
}
