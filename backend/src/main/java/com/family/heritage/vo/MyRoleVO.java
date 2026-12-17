package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 当前用户在家族内的角色出参
 */
@Data
@Builder
public class MyRoleVO {

    /** family_admin / household_admin / member */
    private String role;

    private Long householdId;

    private String householdName;
}
