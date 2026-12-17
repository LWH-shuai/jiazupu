package com.family.heritage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 藏品媒体文件入参（文件先上传拿 storageKey，可单独填选集标题）
 */
@Data
public class MediaInputDTO {

    @NotBlank(message = "文件 storageKey 不能为空")
    private String storageKey;

    /** 选集标题（选填，空则展示端用藏品标题+序号） */
    @Size(max = 200, message = "文件标题最长 200 个字符")
    private String title;
}
