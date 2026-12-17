package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 内容点赞表数据对象（uk_target_user 唯一：一人对同一目标仅一条，再次点赞 = 取消）
 */
@Data
@TableName("content_like")
public class ContentLikeDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    /** timeline_event / museum_item */
    private String targetType;

    private Long targetId;

    private Long userId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
