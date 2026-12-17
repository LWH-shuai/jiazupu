package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族历史出参（当前生效版本）
 */
@Data
@Builder
public class FamilyHistoryVO {

    private Long id;

    private Long familyId;

    private String title;

    private String content;

    /** 当前版本号 */
    private Integer version;

    private String updatedByName;

    private LocalDateTime updatedAt;
}
