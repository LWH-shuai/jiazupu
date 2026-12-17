package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 留言入参
 */
@Data
public class MessageSaveDTO {

    @NotBlank(message = "留言内容不能为空")
    @Size(max = 1000, message = "留言最长 1000 个字符")
    private String content;
}
