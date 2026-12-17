package com.family.heritage.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 离婚操作入参：从族谱移除的一方
 */
@Data
public class DivorceDTO {

    /** 离婚时从族谱移除的一方（必须是该婚姻的 husbandId 或 wifeId） */
    @NotNull(message = "请选择要移除的一方")
    private Long removePersonId;
}
