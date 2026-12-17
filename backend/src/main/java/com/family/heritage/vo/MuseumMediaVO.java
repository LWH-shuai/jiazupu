package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 藏品文件出参
 */
@Data
@Builder
public class MuseumMediaVO {

    private Long id;

    /** 访问地址（local 相对路径 / cos 签名 URL） */
    private String accessUrl;

    /** 选集标题（空则前端用藏品标题+序号兜底） */
    private String title;

    /** image/audio/video/pdf */
    private String fileType;

    private Long fileSize;
}
