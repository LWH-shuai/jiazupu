package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家庭分支表数据对象（分户）
 */
@Data
@TableName("household")
public class HouseholdDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    /** 分支名称（如「长房」「二房」） */
    private String name;

    /** 分支始祖 person.id */
    private Long ancestorId;

    private String intro;

    private Integer sortOrder;

    private String ext;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
