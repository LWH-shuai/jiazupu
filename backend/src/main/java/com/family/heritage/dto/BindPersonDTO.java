package com.family.heritage.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 绑定谱系人物入参（成员自行绑定/修改）
 */
@Data
public class BindPersonDTO {

    @NotNull(message = "请选择要绑定的族谱人物")
    private Long personId;

    /** 辈分（可选） */
    private Integer generation;
}
