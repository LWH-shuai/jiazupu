package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 时间轴事件出参
 */
@Data
@Builder(toBuilder = true)
public class TimelineEventVO {

    private Long id;

    private Long householdId;

    /** 分支名称（null=家族公共大事） */
    private String householdName;

    private String title;

    private String content;

    private String eventDateDesc;

    private String endDateDesc;

    private Integer sortYear;

    private String category;

    private String tags;

    /** 封面访问地址（null=无封面） */
    private String coverUrl;

    /** 封面存储键（编辑回显用） */
    private String coverKey;

    private String status;

    /** 投稿人昵称 */
    private String submitterName;

    private String reviewComment;

    private LocalDateTime createdAt;
}
