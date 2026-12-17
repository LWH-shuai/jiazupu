package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 文件上传出参
 */
@Data
@Builder
public class FileUploadVO {

    private String storageKey;

    private String accessUrl;
}
