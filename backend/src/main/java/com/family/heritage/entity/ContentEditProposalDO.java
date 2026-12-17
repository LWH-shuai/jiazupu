package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通用编辑提案表数据对象（修改/删除已有内容需家族管理员审核）
 * 时间 2026.8.29
 */
@Data
@TableName("content_edit_proposal")
public class ContentEditProposalDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    /** timeline_event / family_history / museum_item */
    private String targetType;

    private Long targetId;

    /** UPDATE / DELETE */
    private String action;

    /** 修改后的完整字段快照（JSON 文本） */
    private String proposedData;

    private Long userId;

    /** PENDING / APPROVED / REJECTED */
    private String status;

    private Long reviewerId;

    private String reviewComment;

    private LocalDateTime reviewedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
