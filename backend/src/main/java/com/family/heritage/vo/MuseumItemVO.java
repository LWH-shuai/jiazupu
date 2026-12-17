package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 博物馆藏品出参（含媒体文件）
 */
@Data
@Builder
public class MuseumItemVO {

    private Long id;

    private Long householdId;

    private String householdName;

    /** photo/scan/letter/object/audio/video */
    private String type;

    private String title;

    private String description;

    private Integer sortYear;

    private String tags;

    private String status;

    private String submitterName;

    private Integer viewCount;

    private String reviewComment;

    private LocalDateTime createdAt;

    /** 视频封面访问地址（仅视频且上传了封面时返回） */
    private String coverUrl;

    /** 音频转写文字（仅音频且已转写时返回） */
    private String transcript;

    private List<MuseumMediaVO> media;
}
