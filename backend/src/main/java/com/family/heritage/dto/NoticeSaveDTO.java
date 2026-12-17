package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 公告发布/编辑入参
 */
@Data
public class NoticeSaveDTO {

    @NotBlank(message = "公告标题不能为空")
    @Size(max = 200, message = "标题最长 200 个字符")
    private String title;

    @Size(max = 10000, message = "内容最长 10000 个字符")
    private String content;

    /** 是否置顶 */
    private Integer isTop;
}
