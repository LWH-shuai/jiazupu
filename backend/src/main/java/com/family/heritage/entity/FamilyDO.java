package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族表数据对象
 */
@Data
@TableName("family")
public class FamilyDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String name;

    private String surname;

    /** 祖籍/发源地 */
    private String originPlace;

    private String intro;

    /** 辈分字基准世代（列表第 1 条对应的世数，如 5 → 第 1 条为第 5 世） */
    private Integer generationBase;

    private String coverUrl;

    /** 家族封面存储键（展示时转签名 URL，优先于 coverUrl） */
    private String coverKey;

    /** 创建者 = 首任家族管理员 */
    private Long creatorId;

    /** 唯一邀请码（加入家族的唯一凭证，管理员可重置） */
    private String inviteCode;

    /** 成员数（冗余统计） */
    private Integer memberCount;

    /** 1正常 0封禁 */
    private Integer status;

    private String ext;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
