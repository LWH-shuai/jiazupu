package com.family.heritage.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 博物馆藏品投稿入参（文件先上传拿 storageKey，随表单提交）
 */
@Data
public class MuseumItemSaveDTO {

    /** 归档分支（可选） */
    private Long householdId;

    /** photo/scan/letter/object/audio/video */
    @NotBlank(message = "藏品类型不能为空")
    private String type;

    @NotBlank(message = "藏品名称不能为空")
    @Size(max = 200, message = "名称最长 200 个字符")
    private String title;

    /** 背后家族故事 */
    @Size(max = 10000, message = "故事描述最长 10000 个字符")
    private String description;

    /** 年代 */
    private Integer sortYear;

    /** 标签（逗号分隔） */
    @Size(max = 200, message = "标签最长 200 个字符")
    private String tags;

    /** 媒体文件列表（投稿时必须至少一个，每项可带选集标题） */
    @NotEmpty(message = "请至少上传一个文件")
    @Valid
    private List<MediaInputDTO> media;

    /** 视频封面 storageKey（可选，仅视频藏品允许） */
    private String coverKey;

    /** 兼容取所有 storageKey（内部用） */
    public List<String> getStorageKeys() {
        return media == null ? null : media.stream().map(MediaInputDTO::getStorageKey).toList();
    }
}
