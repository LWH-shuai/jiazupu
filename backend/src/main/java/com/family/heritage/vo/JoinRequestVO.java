package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 入族申请出参（审核中心）
 */
@Data
@Builder
public class JoinRequestVO {

    private Long id;

    /** 申请加入的家族（个人中心展示用） */
    private Long familyId;

    private String familyName;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String phone;

    private Long householdId;

    private String householdName;

    private Long personId;

    private String personName;

    private Integer generation;

    private String realName;

    private String reason;

    private String status;

    private String reviewComment;

    private LocalDateTime createdAt;
}
