package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族时间轴事件表数据对象（投稿与修改均需家族管理员审核）
 */
@Data
@TableName("timeline_event")
public class TimelineEventDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    /** 所属分支；NULL=家族公共大事 */
    private Long householdId;

    private String title;

    private String content;

    /** 开始时间（文本描述，如「1960s」「民国初年」） */
    private String eventDateDesc;

    /** 结束时间（支持时间段事件） */
    private String endDateDesc;

    /** 年代筛选用数值年份 */
    private Integer sortYear;

    /** 分类：迁徙/祭祖/喜事/变故/分支发展/寿辰/其他 */
    private String category;

    /** 标签（逗号分隔） */
    private String tags;

    /** 事件封面存储键（null=无封面） */
    private String coverKey;

    /** PENDING / APPROVED / REJECTED */
    private String status;

    private Long submitterId;

    private Long reviewerId;

    private String reviewComment;

    private LocalDateTime reviewedAt;

    private String ext;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
