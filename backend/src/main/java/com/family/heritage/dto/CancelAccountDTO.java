package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 注销账号入参（密码确认）
 */
@Data
public class CancelAccountDTO {

    @NotBlank(message = "登录密码不能为空")
    private String password;
}
