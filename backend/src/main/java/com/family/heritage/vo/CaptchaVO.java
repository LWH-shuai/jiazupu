package com.family.heritage.vo;

/**
 * 图形验证码
 *
 * @param captchaId 验证码标识（注册时回传）
 * @param image     图片 data URI（data:image/png;base64,...）
 */
public record CaptchaVO(String captchaId, String image) {
}
