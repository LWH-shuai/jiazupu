package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族历史主文档数据对象（每家族一份，始终只有审核通过的最新版本生效）
 */
@Data
@TableName("family_history")
public class FamilyHistoryDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    private String title;

    private String content;

    /** 版本号（每次审核通过 +1） */
    private Integer version;

    private Long updatedBy;

    private String ext;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
