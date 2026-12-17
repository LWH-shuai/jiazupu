package com.family.heritage.common;

import lombok.Getter;

/**
 * 错误码分段：
 * 1xxx 通用参数 ｜ 2xxx 认证与用户 ｜ 3xxx 家族 ｜ 4xxx 族谱 ｜ 5xxx 内容 ｜ 9xxx 系统
 */
@Getter
public enum ResultCode {

    // ---- 通用 ----
    PARAM_ERROR(1000, "参数错误"),
    REQUEST_BODY_ERROR(1001, "请求体格式错误"),

    // ---- 认证与用户 ----
    UNAUTHORIZED(2001, "未登录或登录已失效"),
    FORBIDDEN(2002, "无权限操作"),
    PHONE_EXISTS(2003, "该手机号已注册"),
    CODE_ERROR(2004, "验证码错误或已过期"),
    CODE_TOO_FREQUENT(2005, "验证码发送过于频繁，请稍后再试"),
    USER_NOT_FOUND(2006, "手机号或密码错误"),
    ACCOUNT_DISABLED(2007, "账号已被禁用"),

    // ---- 家族 ----
    FAMILY_NOT_FOUND(3001, "家族不存在"),
    NOT_FAMILY_MEMBER(3002, "你不是该家族成员"),
    HOUSEHOLD_NOT_FOUND(3003, "家庭分支不存在"),
    INVITE_CODE_INVALID(3004, "邀请码无效"),
    JOIN_REQUEST_EXISTS(3005, "你已有待审核的入族申请"),
    ALREADY_MEMBER(3006, "你已是该家族成员"),
    HOUSEHOLD_HAS_MEMBERS(3007, "该分支下仍有成员或人物，无法删除"),
    JOIN_REQUEST_NOT_FOUND(3008, "入族申请不存在"),
    MEMBER_NOT_FOUND(3009, "该成员不存在"),
    CANNOT_REMOVE_ADMIN(3010, "不能移出家族管理员"),

    // ---- 族谱 ----
    PERSON_NOT_FOUND(4001, "人物不存在"),
    PERSON_HAS_CHILDREN(4002, "不能删除有后代的人物"),
    PERSON_ALREADY_BOUND(4003, "该人物已被其他账号绑定"),
    PERSON_NOT_IN_HOUSEHOLD(4004, "无权操作其他分支的人物"),
    MARRIAGE_NOT_FOUND(4005, "婚姻关系不存在"),
    PERSON_INVALID_RELATION(4006, "父母或配偶须与本人物同属一个家族"),
    MARRIAGE_EXISTS(4007, "该对夫妻已存在配偶关系"),
    MARRIAGE_NOT_ONGOING(4008, "该婚姻已解除，无需离婚"),

    // ---- 内容 ----
    CONTENT_NOT_FOUND(5001, "内容不存在"),
    ALREADY_REVIEWED(5002, "该内容已审核，不可重复审核"),

    // ---- 文件 ----
    FILE_TYPE_NOT_ALLOWED(6001, "不支持的文件类型"),
    FILE_TOO_LARGE(6002, "文件大小超出限制"),

    // ---- 系统 ----
    SERVER_ERROR(9999, "服务器开小差了，请稍后再试");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
