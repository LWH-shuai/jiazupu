package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 留言出参
 */
@Data
@Builder
public class MessageVO {

    private Long id;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String content;

    private LocalDateTime createdAt;

    /** 是否本人留言（前端展示/删除控制） */
    private Boolean mine;
}
