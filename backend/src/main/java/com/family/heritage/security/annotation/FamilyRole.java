package com.family.heritage.security.annotation;

import com.family.heritage.common.RoleType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 家族成员权限注解：声明接口的最低允许角色（角色等级：member < household_admin < family_admin）。
 * 需能解析 familyId（@PathVariable("familyId") 或 DTO 的 getFamilyId()）。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface FamilyRole {

    /**
     * 最低允许角色
     */
    RoleType value() default RoleType.MEMBER;
}
