package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族公告表数据对象
 */
@Data
@TableName("family_notice")
public class FamilyNoticeDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    private String title;

    private String content;

    /** 是否置顶 */
    private Integer isTop;

    private Long publisherId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
