package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家史博物馆藏品表数据对象
 */
@Data
@TableName("museum_item")
public class MuseumItemDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    /** 归档分支 */
    private Long householdId;

    /** photo老照片/scan旧家谱扫描/letter家书/object老物件/audio口述史录音/video视频 */
    private String type;

    private String title;

    /** 背后家族故事 */
    private String description;

    /** 年代 */
    private Integer sortYear;

    /** 标签（逗号分隔） */
    private String tags;

    /** PENDING / APPROVED / REJECTED */
    private String status;

    private Long submitterId;

    private Integer viewCount;

    private Long reviewerId;

    private String reviewComment;

    private LocalDateTime reviewedAt;

    private String ext;

    /** 视频封面存储键（仅视频藏品可选；展示时优先于视频第一帧） */
    private String coverKey;

    /** 音频转写文字（AI 口述史转写） */
    private String transcript;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
