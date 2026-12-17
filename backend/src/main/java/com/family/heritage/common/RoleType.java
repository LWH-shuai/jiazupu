package com.family.heritage.common;

import lombok.Getter;

/**
 * 家族内角色（角色是「家族内」维度，存于 family_member 表，不入 JWT）
 * 权限等级：成员 < 家庭管理员 < 家族管理员
 */
@Getter
public enum RoleType {

    MEMBER("member", 1),
    HOUSEHOLD_ADMIN("household_admin", 2),
    FAMILY_ADMIN("family_admin", 3);

    private final String code;
    private final int level;

    RoleType(String code, int level) {
        this.code = code;
        this.level = level;
    }

    /**
     * 当前角色是否满足最低角色要求
     */
    public boolean allow(RoleType required) {
        return this.level >= required.level;
    }

    public static RoleType fromCode(String code) {
        for (RoleType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return MEMBER;
    }
}
