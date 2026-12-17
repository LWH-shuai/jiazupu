package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 入族申请表数据对象
 */
@Data
@TableName("family_join_request")
public class FamilyJoinRequestDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private Long familyId;

    /** 想加入的分支（可选） */
    private Long householdId;

    /** 申请时绑定的谱系人物（可选） */
    private Long personId;

    /** 辈分（可选） */
    private Integer generation;

    private String realName;

    /** 与家族的关系说明 */
    private String reason;

    /** PENDING / APPROVED / REJECTED / CANCELLED */
    private String status;

    private Long reviewerId;

    private String reviewComment;

    private LocalDateTime reviewedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
