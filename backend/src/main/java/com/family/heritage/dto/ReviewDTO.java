package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 审核操作入参（通用：入族申请/时间轴/博物馆/编辑提案）
 */
@Data
public class ReviewDTO {

    @NotBlank(message = "审核动作不能为空")
    @Pattern(regexp = "APPROVE|REJECT", message = "审核动作只能为 APPROVE 或 REJECT")
    private String action;

    @Size(max = 500, message = "审核意见最长 500 个字符")
    private String comment;

    /** 拒绝意见（可选，最长 200 字符）：comment 未传时的别名，REJECT 时写入 review_comment 列 */
    @Size(max = 200, message = "拒绝意见最长 200 个字符")
    private String reviewComment;

    /**
     * 审核意见取值：comment 优先，未传时取 reviewComment（拒绝时落库 review_comment 列）
     */
    public String effectiveComment() {
        return (comment != null && !comment.isBlank()) ? comment : reviewComment;
    }
}
