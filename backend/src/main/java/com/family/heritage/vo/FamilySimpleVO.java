package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 我的家族列表出参
 */
@Data
@Builder
public class FamilySimpleVO {

    private Long id;

    private String name;

    private String surname;

    private String coverUrl;

    private Integer memberCount;

    /** 族人数量（族谱人物数，软删除不计） */
    private Integer personCount;

    /** 支派（分户）数量 */
    private Integer householdCount;

    /** 当前用户在该家族的角色 */
    private String myRole;

    /** 所属分支名称（家庭管理员/成员） */
    private String householdName;

    private String intro;
}
