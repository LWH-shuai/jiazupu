package com.family.heritage.security;

/**
 * 认证主体：仅存 userId。
 * 家族内角色不入 token（用户在 A 家族是管理员、在 B 家族可能是普通成员），
 * 业务权限由自研注解按家族上下文查库校验。
 */
public record UserPrincipal(Long userId) {
}
