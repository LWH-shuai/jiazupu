package com.family.heritage.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 族谱人物新增/编辑入参
 */
@Data
public class PersonSaveDTO {

    /** 所属分支（家族管理员可指定；家庭管理员创建时强制为自己分支） */
    private Long householdId;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名最长 50 个字符")
    private String name;

    @Size(max = 100, message = "字/号最长 100 个字符")
    private String alias;

    /** 0未知 1男 2女 */
    private Integer gender;

    private Long fatherId;

    private Long motherId;

    /** 第几世 */
    private Integer generation;

    @Size(max = 20, message = "字辈最长 20 个字符")
    private String generationName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime birthDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deathDate;

    private Integer sortYear;

    private Integer isLiving;

    @Size(max = 200, message = "籍贯最长 200 个字符")
    private String originPlace;

    @Size(max = 10000, message = "生平简介最长 10000 个字符")
    private String biography;

    /** 人像 storageKey */
    private String photoUrl;
}
