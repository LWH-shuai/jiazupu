package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 编辑家族资料入参
 */
@Data
public class UpdateFamilyDTO {

    @NotBlank(message = "家族名称不能为空")
    @Size(max = 100, message = "家族名称最长 100 个字符")
    private String name;

    @Size(max = 20, message = "姓氏最长 20 个字符")
    private String surname;

    @Size(max = 100, message = "发源地最长 100 个字符")
    private String originPlace;

    @Size(max = 5000, message = "简介最长 5000 个字符")
    private String intro;

    private String coverUrl;
}
