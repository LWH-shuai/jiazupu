package com.family.heritage.security.annotation;

import com.family.heritage.common.RoleType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 家庭分支权限注解：操作某个分支（householdId）时，校验操作者必须为该分支的家庭管理员
 * （或家族管理员可操作所有分支）。需能解析 householdId（@PathVariable 或 DTO 的 getHouseholdId()）。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface HouseholdRole {

    /**
     * 最低允许角色（默认家庭管理员）
     */
    RoleType value() default RoleType.HOUSEHOLD_ADMIN;
}
