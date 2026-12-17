package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 编辑提案出参（审核中心）
 */
@Data
@Builder
public class ProposalVO {

    private Long id;

    /** timeline_event / family_history / museum_item */
    private String targetType;

    private Long targetId;

    /** 目标对象当前标题（便于审核对照） */
    private String targetTitle;

    /** UPDATE / DELETE */
    private String action;

    private Long userId;

    private String userNickname;

    private String status;

    private String reviewComment;

    private LocalDateTime createdAt;

    /** 提案修改后的完整字段快照（JSON 文本，仅 UPDATE 提案有值） */
    private String proposedData;

    /** 目标内容当前线上快照（JSON 文本，用于审核对比；目标已删除则为空对象） */
    private String currentData;
}
