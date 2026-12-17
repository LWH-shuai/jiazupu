package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族成员出参（通讯录/成员管理共用）
 */
@Data
@Builder
public class FamilyMemberVO {

    private Long userId;

    private String nickname;

    private String avatarUrl;

    /** 不脱敏手机号 */
    private String phone;

    private String role;

    private Long householdId;

    private String householdName;

    /** 绑定的谱系人物 */
    private Long personId;

    private String personName;

    /** 辈分 */
    private Integer generation;

    /** 1创建 2申请加入 3管理员添加 */
    private Integer joinType;

    private LocalDateTime joinedAt;
}
