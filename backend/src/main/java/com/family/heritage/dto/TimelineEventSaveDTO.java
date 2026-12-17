package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 时间轴事件投稿/编辑入参
 */
@Data
public class TimelineEventSaveDTO {

    /** 所属分支；null=家族公共大事 */
    private Long householdId;

    @NotBlank(message = "事件标题不能为空")
    @Size(max = 200, message = "标题最长 200 个字符")
    private String title;

    @Size(max = 10000, message = "内容最长 10000 个字符")
    private String content;

    /** 开始时间（文本描述，如「1960s」「民国初年」） */
    @Size(max = 50, message = "开始时间描述最长 50 个字符")
    private String eventDateDesc;

    /** 结束时间（支持时间段事件） */
    @Size(max = 50, message = "结束时间描述最长 50 个字符")
    private String endDateDesc;

    /** 年代筛选用数值年份 */
    private Integer sortYear;

    /** 分类：迁徙/祭祖/喜事/变故/分支发展/寿辰/其他 */
    @Size(max = 20, message = "分类最长 20 个字符")
    private String category;

    /** 标签（逗号分隔） */
    @Size(max = 200, message = "标签最长 200 个字符")
    private String tags;

    /** 事件封面存储键（前端先上传后提交） */
    @Size(max = 500, message = "封面存储键不合法")
    private String coverKey;
}
