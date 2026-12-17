package com.family.heritage.service;

import com.family.heritage.dto.CommentSaveDTO;
import com.family.heritage.dto.LikeToggleDTO;
import com.family.heritage.vo.CommentVO;
import com.family.heritage.vo.LikeBatchVO;
import com.family.heritage.vo.LikeStateVO;

import java.util.List;

/**
 * 内容互动服务：评论 + 点赞（时间轴事件 / 博物馆藏品）
 */
public interface InteractionService {

    List<CommentVO> listComments(Long familyId, String targetType, Long targetId);

    /** 某根评论的全部楼中楼回复 */
    List<CommentVO> listReplies(Long familyId, Long rootCommentId);

    CommentVO addComment(Long familyId, CommentSaveDTO dto, Long userId);

    /** 删除评论（本人或家族管理员） */
    void deleteComment(Long familyId, Long commentId, Long userId);

    /**
     * 删除指定内容的全部评论与点赞（内容主体删除时级联清理）。
     * 仅做数据库清理，调用方需在事务内调用以保证与主体删除的原子性。
     */
    void deleteInteractions(Long familyId, String targetType, Long targetId);

    /** 点赞/取消点赞，返回最新状态 */
    LikeStateVO toggleLike(Long familyId, LikeToggleDTO dto, Long userId);

    LikeStateVO likeState(Long familyId, String targetType, Long targetId, Long userId);

    /** 批量点赞状态（列表页徽标） */
    List<LikeBatchVO> batchLikeState(Long familyId, String targetType, List<Long> targetIds, Long userId);
}
