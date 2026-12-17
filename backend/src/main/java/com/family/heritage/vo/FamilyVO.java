package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族详情出参
 */
@Data
@Builder
public class FamilyVO {

    private Long id;

    private String name;

    private String surname;

    private String originPlace;

    private String intro;

    /** 辈分字配置（逗号分隔；添加族人时作为下拉选项） */
    private String generationChars;

    /** 辈分字基准世代（列表第 1 条对应的世数；null 按第 1 世起算） */
    private Integer generationBase;

    private String coverUrl;

    private Integer memberCount;

    /** 族人数量（族谱人物数，软删除不计） */
    private Integer personCount;

    /** 分支数量 */
    private Integer householdCount;

    private LocalDateTime createdAt;

    /** 当前用户在该家族的角色 */
    private String myRole;

    /** 唯一邀请码（仅家族管理员可见，其他角色为 null） */
    private String inviteCode;
}
