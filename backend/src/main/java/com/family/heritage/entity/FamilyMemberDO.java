package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族成员表数据对象（用户×家族关系 + 家族内角色）
 */
@Data
@TableName("family_member")
public class FamilyMemberDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private Long familyId;

    /** 所属分支；家族管理员为 NULL（代表全家族） */
    private Long householdId;

    /** family_admin / household_admin / member */
    private String role;

    /** 1创建 2申请加入 3管理员添加 */
    private Integer joinType;

    /** 绑定的谱系人物 person.id（可空） */
    private Long personId;

    /** 辈分（未绑定人物时声明所属辈分） */
    private Integer generation;

    /** 1正常 0已移出 */
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
