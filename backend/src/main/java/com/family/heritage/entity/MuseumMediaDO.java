package com.family.heritage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 博物馆藏品文件表数据对象（一个藏品多文件，如一本家谱扫 20 页）
 */
@Data
@TableName("museum_media")
public class MuseumMediaDO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long itemId;

    /** 对象存储键（OSS/COS key） */
    private String storageKey;

    /** 媒体标题（选集名，选填；空则展示端用藏品标题+序号） */
    private String title;

    /** image/audio/video/pdf */
    private String fileType;

    private Long fileSize;

    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
