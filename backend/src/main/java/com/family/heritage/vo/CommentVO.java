package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论出参（B 站楼中楼：根评论列表 + 每楼回复）
 */
@Data
@Builder
public class CommentVO {

    private Long id;

    private String targetType;

    private Long targetId;

    private Long userId;

    private Long parentId;

    private Long rootId;

    private String nickname;

    private String avatarUrl;

    private String content;

    private LocalDateTime createdAt;

    /** 楼中楼回复总数（仅根评论有值） */
    private Long replyCount;

    /** 楼中楼回复预览（仅根评论，前 2 条） */
    private List<CommentVO> replies;
}
