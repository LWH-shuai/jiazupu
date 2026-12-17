package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 配偶关系出参
 */
@Data
@Builder
public class MarriageVO {

    private Long id;

    private Long husbandId;

    private Long wifeId;

    private Integer marriageType;

    private String marriageDateDesc;

    private String divorceDateDesc;

    private String note;
}
