package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 族谱人物表数据对象（双亲指针模型，人物独立于账号体系，无需注册即可建档）
 */
@Data
@TableName("person")
public class PersonDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    private Long householdId;

    private String name;

    /** 字/号 */
    private String alias;

    /** 0未知 1男 2女 */
    private Integer gender;

    /** 生父（双亲指针之一） */
    private Long fatherId;

    /** 生母（同父异母靠此区分） */
    private Long motherId;

    /** 第几世（1=始祖） */
    private Integer generation;

    /** 字辈（如「德」字辈） */
    private String generationName;

    /** 出生时间 */
    @TableField("birth_date_desc")
    private LocalDateTime birthDate;

    /** 去世时间 */
    @TableField("death_date_desc")
    private LocalDateTime deathDate;

    /** 年代筛选/排序用数值年份 */
    private Integer sortYear;

    /** 是否在世 */
    private Integer isLiving;

    private String originPlace;

    private String biography;

    /** 人像照片（未绑定账号时使用） */
    private String photoUrl;

    /** 物化路径预留（未来大数据量优化用） */
    private String path;

    /** 逻辑删除（保护血缘链完整） */
    @TableLogic
    private Integer deleted;

    private Long createdBy;

    private Long updatedBy;

    private String ext;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
