package com.family.heritage.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 族谱人物出参
 */
@Data
@Builder
public class PersonVO {

    private Long id;

    private Long householdId;

    private String name;

    private String alias;

    private Integer gender;

    private Long fatherId;

    private Long motherId;

    private Integer generation;

    private String generationName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime birthDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deathDate;

    private Integer sortYear;

    private Integer isLiving;

    private String originPlace;

    private String biography;

    /** 照片访问地址（签名 URL，展示用） */
    private String photoUrl;

    /** 照片存储 key（编辑回传保存用，与库中 photo_url 一致） */
    private String photoKey;

    /** 绑定账号头像（族谱树节点人像优先展示） */
    private String avatarUrl;

    /** 绑定账号用户 ID（未绑定为 null） */
    private Long boundUserId;

    /** 绑定账号昵称 */
    private String boundNickname;
}
