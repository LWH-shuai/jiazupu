package com.family.heritage.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 人物合并入参：把路径中的 personId（重复档案）并入 targetPersonId
 */
@Data
public class MergePersonDTO {

    @NotNull(message = "目标人物不能为空")
    private Long targetPersonId;
}
