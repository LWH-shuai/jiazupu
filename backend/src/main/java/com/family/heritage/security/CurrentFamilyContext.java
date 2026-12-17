package com.family.heritage.security;

import com.family.heritage.common.RoleType;

/**
 * 当前请求的家族上下文（ThreadLocal）：
 * 权限切面校验通过后填充，供 Service 层做数据范围过滤（如家庭管理员只能操作本分支）。
 */
public final class CurrentFamilyContext {

    private CurrentFamilyContext() {
    }

    public record FamilyContext(Long userId, Long familyId, Long householdId, RoleType role) {
    }

    private static final ThreadLocal<FamilyContext> HOLDER = new ThreadLocal<>();

    public static void set(FamilyContext context) {
        HOLDER.set(context);
    }

    /**
     * 获取当前家族上下文（未填充返回 null）
     */
    public static FamilyContext get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
