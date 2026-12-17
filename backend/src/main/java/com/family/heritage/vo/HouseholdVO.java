package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 家庭分支出参
 */
@Data
@Builder
public class HouseholdVO {

    private Long id;

    private Long familyId;

    private String name;

    private Long ancestorId;

    /** 分支始祖姓名 */
    private String ancestorName;

    private String intro;

    private Integer sortOrder;

    /** 分支成员数（含人物数） */
    private Long memberCount;
}
