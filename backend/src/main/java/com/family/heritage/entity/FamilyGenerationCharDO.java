package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族辈分字配置表数据对象（family_id 关联，独立于 family 表，便于后台管理系统维护）
 */
@Data
@TableName("family_generation_char")
public class FamilyGenerationCharDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    /** 辈分字（如 德/明/永/传） */
    private String charValue;

    /** 排序号（按配置顺序） */
    private Integer sortNo;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
