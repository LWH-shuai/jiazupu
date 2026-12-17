package com.family.heritage.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 配偶关系新增/编辑入参
 */
@Data
public class MarriageSaveDTO {

    @NotNull(message = "夫不能为空")
    private Long husbandId;

    @NotNull(message = "妻不能为空")
    private Long wifeId;

    /** 1正室 2续弦 3侧室/妾 4入赘 5其他 */
    private Integer marriageType;

    @Size(max = 50, message = "结婚时间描述最长 50 个字符")
    private String marriageDateDesc;

    @Size(max = 50, message = "离婚/丧偶时间描述最长 50 个字符")
    private String divorceDateDesc;

    @Size(max = 200, message = "备注最长 200 个字符")
    private String note;
}
