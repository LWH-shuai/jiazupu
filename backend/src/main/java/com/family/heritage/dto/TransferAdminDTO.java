package com.family.heritage.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 转让家族管理员入参
 */
@Data
public class TransferAdminDTO {

    @NotNull(message = "目标成员不能为空")
    private Long targetUserId;
}
