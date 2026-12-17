package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家族留言墙表数据对象
 */
@Data
@TableName("message")
public class MessageDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    private Long userId;

    private String content;

    /** 1正常 2被管理员删除 */
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
