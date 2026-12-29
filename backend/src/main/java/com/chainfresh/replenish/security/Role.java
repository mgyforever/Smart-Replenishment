package com.chainfresh.replenish.security;

/**
 * 系统角色：总部管理员、区域督导、门店店长。
 */
public enum Role {
    ADMIN("总部管理员"),
    SUPERVISOR("区域督导"),
    MANAGER("店长");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static String labelOf(String value) {
        for (Role role : values()) {
            if (role.name().equals(value)) {
                return role.label;
            }
        }
        return value == null ? "未知角色" : value;
    }
}
