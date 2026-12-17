package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表数据对象（对应表 user）
 */
@Data
@TableName("user")
public class UserDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 手机号（登录账号） */
    private String phone;

    /** BCrypt 密码哈希（仅写入，序列化响应时隐藏） */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    private String nickname;

    private String avatarUrl;

    /** 0未知 1男 2女 */
    private Integer gender;

    /** 1正常 0禁用 */
    private Integer status;

    /** 最后登录时间 */
    private LocalDateTime lastLoginAt;

    /** 扩展字段（JSON 文本，自定义属性） */
    private String ext;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
