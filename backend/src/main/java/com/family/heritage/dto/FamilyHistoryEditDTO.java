package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 家族历史编辑入参（管理员直接编辑 / 成员提交提案共用）
 */
@Data
public class FamilyHistoryEditDTO {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题最长 200 个字符")
    private String title;

    @Size(max = 100000, message = "内容最长 100000 个字符")
    private String content;
}
