package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建家庭分支入参
 */
@Data
public class CreateHouseholdDTO {

    @NotBlank(message = "分支名称不能为空")
    @Size(max = 100, message = "分支名称最长 100 个字符")
    private String name;

    /** 分支始祖 person.id */
    private Long ancestorId;

    @Size(max = 500, message = "简介最长 500 个字符")
    private String intro;

    private Integer sortOrder;
}
