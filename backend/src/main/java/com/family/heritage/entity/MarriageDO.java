package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 配偶关系表数据对象（多配偶=多条记录；再婚=按年份排序）
 */
@Data
@TableName("marriage")
public class MarriageDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    private Long husbandId;

    private Long wifeId;

    /** 1正室 2续弦 3侧室/妾 4入赘 5其他 */
    private Integer marriageType;

    private String marriageDateDesc;

    /** 离婚/丧偶分界（再婚依据） */
    private String divorceDateDesc;

    private String note;

    private String ext;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
