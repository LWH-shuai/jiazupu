package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 登录/注册成功出参
 */
@Data
@Builder
public class LoginVO {

    private String token;

    private Long userId;

    private String nickname;

    private String phone;
    //头像网络地址
    private String avatarUrl;
}
