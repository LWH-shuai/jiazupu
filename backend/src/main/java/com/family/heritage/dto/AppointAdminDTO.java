package com.family.heritage.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 任免家庭管理员入参
 */
@Data
public class AppointAdminDTO {

    @NotNull(message = "用户不能为空")
    private Long userId;

    /** 目标分支；为 null 表示撤销家庭管理员（降为普通成员） */
    private Long householdId;
}
