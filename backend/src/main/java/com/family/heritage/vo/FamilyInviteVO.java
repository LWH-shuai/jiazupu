package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 邀请码查询家族出参（加入页用，非成员可见）
 */
@Data
@Builder
public class FamilyInviteVO {

    private Long familyId;

    private String familyName;

    private String surname;

    private String intro;

    /** 可加入的分支列表 */
    private List<HouseholdVO> households;
}
