package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内通知出参
 */
@Data
@Builder
public class NotificationVO {

    private Long id;

    /** 关联家族ID（系统级通知为 NULL） */
    private Long familyId;

    /** JOIN_APPROVED/JOIN_REJECTED/SUBMIT_PENDING/SUBMIT_APPROVED/SUBMIT_REJECTED/NEW_NOTICE/SYSTEM */
    private String type;

    private String title;

    private String content;

    /** 关联对象类型（跳转用） */
    private String targetType;

    private Long targetId;

    private Integer isRead;

    private LocalDateTime createdAt;
}
