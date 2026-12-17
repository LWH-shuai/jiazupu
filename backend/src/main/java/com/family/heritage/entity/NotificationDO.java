package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内通知表数据对象
 */
@Data
@TableName("notification")
public class NotificationDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    /** 关联家族ID（系统级通知为 NULL） */
    private Long familyId;

    /** JOIN_APPROVED / JOIN_REJECTED / SUBMIT_APPROVED / SUBMIT_REJECTED / NEW_NOTICE / SYSTEM */
    private String type;

    private String title;

    private String content;

    /** 关联对象类型（跳转用） */
    private String targetType;

    private Long targetId;

    /** 是否已读 */
    private Integer isRead;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
