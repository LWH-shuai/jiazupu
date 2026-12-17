package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 内容评论表数据对象（时间轴事件 / 博物馆藏品）
 */
@Data
@TableName("content_comment")
public class CommentDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long familyId;

    /** timeline_event / museum_item */
    private String targetType;

    private Long targetId;

    private Long userId;

    /** 父评论ID（根评论为 NULL；回复的回复统一挂到根评论，B 站楼中楼模式） */
    private Long parentId;

    /** 根评论ID（根评论为 NULL） */
    private Long rootId;

    private String content;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
