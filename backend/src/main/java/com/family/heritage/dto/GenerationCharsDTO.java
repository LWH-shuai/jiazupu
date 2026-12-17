package com.family.heritage.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 辈分字配置入参（后端按中英文逗号/顿号/分号/换行/空格切分归一化，空串表示清空配置）
 */
@Data
public class GenerationCharsDTO {

    @Size(max = 500, message = "辈分字配置最长 500 个字符")
    private String generationChars;

    /** 基准世代：列表第 1 条对应的世数（如 5 → 第 1 条为第 5 世），空表示未设置（按 1 起算） */
    @Min(value = 1, message = "基准世代最小为 1")
    @Max(value = 200, message = "基准世代最大为 200")
    private Integer generationBase;
}
