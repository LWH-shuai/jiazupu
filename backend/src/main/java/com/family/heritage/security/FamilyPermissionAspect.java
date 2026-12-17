package com.family.heritage.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.RoleType;
import com.family.heritage.dao.FamilyMemberDao;
import com.family.heritage.dao.HouseholdDao;
import com.family.heritage.entity.FamilyMemberDO;
import com.family.heritage.entity.HouseholdDO;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.security.annotation.HouseholdRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PathVariable;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

/**
 * 双层管理员权限切面：
 * - @FamilyRole：校验用户在指定家族内的角色等级
 * - @HouseholdRole：校验用户为指定分支的家庭管理员（家族管理员可操作所有分支）
 * 校验通过后填充 CurrentFamilyContext，供 Service 层做数据范围过滤。
 * Spring Security 只负责认证，业务权限全部在此完成。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class FamilyPermissionAspect {

    private final FamilyMemberDao familyMemberDao;
    private final HouseholdDao householdDao;

    @Around("@annotation(familyRole)")
    public Object checkFamilyRole(ProceedingJoinPoint pjp, FamilyRole familyRole) throws Throwable {
        Long userId = SecurityUtils.getUserId();
        Long familyId = resolveFamilyId(pjp);
        FamilyMemberDO member = getActiveMember(userId, familyId);
        RoleType role = RoleType.fromCode(member.getRole());
        if (!role.allow(familyRole.value())) {
            log.warn("权限不足: userId={}, familyId={}, role={}, required={}", userId, familyId, role, familyRole.value());
            throw new BizException(ResultCode.FORBIDDEN);
        }
        CurrentFamilyContext.set(new CurrentFamilyContext.FamilyContext(userId, familyId, member.getHouseholdId(), role));
        try {
            return pjp.proceed();
        } finally {
            CurrentFamilyContext.clear();
        }
    }

    @Around("@annotation(householdRole)")
    public Object checkHouseholdRole(ProceedingJoinPoint pjp, HouseholdRole householdRole) throws Throwable {
        Long userId = SecurityUtils.getUserId();
        Long householdId = resolveHouseholdId(pjp);
        HouseholdDO household = householdDao.selectById(householdId);
        if (household == null) {
            throw new BizException(ResultCode.HOUSEHOLD_NOT_FOUND);
        }
        FamilyMemberDO member = getActiveMember(userId, household.getFamilyId());
        RoleType role = RoleType.fromCode(member.getRole());
        // 家族管理员可操作所有分支；家庭管理员仅可操作自己管辖的分支
        boolean allowed = role == RoleType.FAMILY_ADMIN
                || (role.allow(householdRole.value()) && householdId.equals(member.getHouseholdId()));
        if (!allowed) {
            log.warn("分支权限不足: userId={}, householdId={}, role={}, memberHousehold={}",
                    userId, householdId, role, member.getHouseholdId());
            throw new BizException(ResultCode.FORBIDDEN);
        }
        CurrentFamilyContext.set(new CurrentFamilyContext.FamilyContext(userId, household.getFamilyId(),
                member.getHouseholdId(), role));
        try {
            return pjp.proceed();
        } finally {
            CurrentFamilyContext.clear();
        }
    }

    private FamilyMemberDO getActiveMember(Long userId, Long familyId) {
        FamilyMemberDO member = familyMemberDao.selectOne(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, userId)
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, 1));
        if (member == null) {
            throw new BizException(ResultCode.NOT_FAMILY_MEMBER);
        }
        return member;
    }

    /**
     * 解析 familyId：@PathVariable("familyId") → DTO 的 getFamilyId() → @PathVariable("householdId") 反查分支
     */
    private Long resolveFamilyId(ProceedingJoinPoint pjp) {
        Long fromPath = resolvePathVariable(pjp, "familyId");
        if (fromPath != null) {
            return fromPath;
        }
        Long fromDto = resolveDtoGetter(pjp, "familyId");
        if (fromDto != null) {
            return fromDto;
        }
        Long householdId = resolvePathVariable(pjp, "householdId");
        if (householdId != null) {
            HouseholdDO household = householdDao.selectById(householdId);
            if (household != null) {
                return household.getFamilyId();
            }
        }
        throw new BizException(ResultCode.PARAM_ERROR, "无法解析参数: familyId");
    }

    private Long resolveHouseholdId(ProceedingJoinPoint pjp) {
        Long fromPath = resolvePathVariable(pjp, "householdId");
        if (fromPath != null) {
            return fromPath;
        }
        return resolveDtoGetter(pjp, "householdId");
    }

    private Long resolvePathVariable(ProceedingJoinPoint pjp, String name) {
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        Method method = signature.getMethod();
        Parameter[] parameters = method.getParameters();
        Object[] args = pjp.getArgs();
        for (int i = 0; i < parameters.length; i++) {
            PathVariable pathVariable = parameters[i].getAnnotation(PathVariable.class);
            if (pathVariable == null || args[i] == null) {
                continue;
            }
            String pathName = pathVariable.value().isEmpty() ? parameters[i].getName() : pathVariable.value();
            if (name.equals(pathName)) {
                return (Long) args[i];
            }
        }
        return null;
    }

    private Long resolveDtoGetter(ProceedingJoinPoint pjp, String fieldName) {
        String getterName = "get" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
        for (Object arg : pjp.getArgs()) {
            if (arg == null) {
                continue;
            }
            try {
                Method getter = arg.getClass().getMethod(getterName);
                Object value = getter.invoke(arg);
                if (value != null) {
                    return (Long) value;
                }
            } catch (ReflectiveOperationException ignored) {
                // 无该 getter，忽略
            }
        }
        return null;
    }
}
