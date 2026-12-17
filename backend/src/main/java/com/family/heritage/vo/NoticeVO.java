package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公告出参
 */
@Data
@Builder
public class NoticeVO {

    private Long id;

    private String title;

    private String content;

    private Integer isTop;

    private String publisherName;

    private LocalDateTime createdAt;
}
