package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.family.heritage.security.CurrentFamilyContext;
import com.family.heritage.common.RoleType;
import com.family.heritage.dao.CommentDao;
import com.family.heritage.dao.ContentLikeDao;
import com.family.heritage.dao.TimelineEventDao;
import com.family.heritage.dao.MuseumItemDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.dto.CommentSaveDTO;
import com.family.heritage.dto.LikeToggleDTO;
import com.family.heritage.entity.CommentDO;
import com.family.heritage.entity.ContentLikeDO;
import com.family.heritage.entity.TimelineEventDO;
import com.family.heritage.entity.MuseumItemDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.SensitiveWordChecker;
import com.family.heritage.service.InteractionService;
import org.springframework.transaction.annotation.Transactional;
import com.family.heritage.vo.CommentVO;
import com.family.heritage.vo.LikeBatchVO;
import com.family.heritage.vo.LikeStateVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
/**
 * 内容互动服务实现（评论 + 点赞）
 * 目标合法性：targetType 限 timeline_event / museum_item，且目标必须属于当前家族。
 */
@Service
@RequiredArgsConstructor
public class InteractionServiceImpl implements InteractionService {

    private static final Set<String> ALLOWED_TARGET_TYPES = Set.of("timeline_event", "museum_item");

    private final CommentDao commentDao;
    private final ContentLikeDao contentLikeDao;
    private final TimelineEventDao timelineEventDao;
    private final MuseumItemDao museumItemDao;
    private final UserDao userDao;

    @Override
    public List<CommentVO> listComments(Long familyId, String targetType, Long targetId) {
        validateTargetType(targetType);
        validateTarget(familyId, targetType, targetId);
        // 根评论（B 站楼中楼：回复统一挂 rootId）
        List<CommentDO> roots = commentDao.selectList(new LambdaQueryWrapper<CommentDO>()
                .eq(CommentDO::getTargetType, targetType)
                .eq(CommentDO::getTargetId, targetId)
                .isNull(CommentDO::getRootId)
                .orderByDesc(CommentDO::getId));
        if (roots.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> rootIds = roots.stream().map(CommentDO::getId).toList();
        List<CommentDO> replies = commentDao.selectList(new LambdaQueryWrapper<CommentDO>()
                .in(CommentDO::getRootId, rootIds)
                .orderByAsc(CommentDO::getId));
        Map<Long, List<CommentDO>> repliesByRoot = replies.stream()
                .collect(Collectors.groupingBy(CommentDO::getRootId));
        Map<Long, UserDO> userMap = loadUsers(roots, replies);
        return roots.stream()
                .map(root -> {
                    List<CommentDO> floorReplies = repliesByRoot.getOrDefault(root.getId(), Collections.emptyList());
                    return toVO(root, userMap, (long) floorReplies.size(),
                            floorReplies.stream().limit(2).map(r -> toVO(r, userMap, null, null)).toList());
                })
                .toList();
    }

    @Override
    public List<CommentVO> listReplies(Long familyId, Long rootCommentId) {
        CommentDO root = commentDao.selectById(rootCommentId);
        if (root == null || !familyId.equals(root.getFamilyId())) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "评论不存在");
        }
        List<CommentDO> replies = commentDao.selectList(new LambdaQueryWrapper<CommentDO>()
                .eq(CommentDO::getRootId, rootCommentId)
                .orderByAsc(CommentDO::getId));
        if (replies.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, UserDO> userMap = loadUsers(replies, Collections.emptyList());
        return replies.stream().map(r -> toVO(r, userMap, null, null)).toList();
    }

    @Override
    public CommentVO addComment(Long familyId, CommentSaveDTO dto, Long userId) {
        validateTargetType(dto.getTargetType());
        validateTarget(familyId, dto.getTargetType(), dto.getTargetId());
        // 敏感词兜底过滤
        SensitiveWordChecker.check(dto.getContent());
        CommentDO comment = new CommentDO();
        comment.setFamilyId(familyId);
        comment.setTargetType(dto.getTargetType());
        comment.setTargetId(dto.getTargetId());
        comment.setUserId(userId);
        // 楼中楼：回复的回复统一挂到根评论（B 站模式）
        if (dto.getParentId() != null) {
            CommentDO parent = commentDao.selectById(dto.getParentId());
            if (parent == null || !familyId.equals(parent.getFamilyId())
                    || !dto.getTargetType().equals(parent.getTargetType())
                    || !dto.getTargetId().equals(parent.getTargetId())) {
                throw new BizException(ResultCode.CONTENT_NOT_FOUND, "回复的评论不存在");
            }
            comment.setParentId(parent.getId());
            comment.setRootId(parent.getRootId() != null ? parent.getRootId() : parent.getId());
        }
        comment.setContent(dto.getContent().trim());
        commentDao.insert(comment);
        UserDO user = userDao.selectById(userId);
        return toVO(comment, Map.of(userId, user == null ? new UserDO() : user), null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long familyId, Long commentId, Long userId) {
        CommentDO comment = commentDao.selectById(commentId);
        if (comment == null || !familyId.equals(comment.getFamilyId())) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "评论不存在");
        }
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        boolean isAdmin = ctx != null && ctx.role() == RoleType.FAMILY_ADMIN;
        if (!comment.getUserId().equals(userId) && !isAdmin) {
            throw new BizException(ResultCode.FORBIDDEN, "只能删除自己的评论");
        }
        // 删根评论时连同整层楼中楼回复一起删
        if (comment.getRootId() == null) {
            commentDao.delete(new LambdaQueryWrapper<CommentDO>().eq(CommentDO::getRootId, commentId));
        }
        commentDao.deleteById(commentId);
    }

    @Override
    public void deleteInteractions(Long familyId, String targetType, Long targetId) {
        // 内容主体删除时的级联清理：评论（含楼中楼回复）与点赞记录
        commentDao.delete(new LambdaQueryWrapper<CommentDO>()
                .eq(CommentDO::getFamilyId, familyId)
                .eq(CommentDO::getTargetType, targetType)
                .eq(CommentDO::getTargetId, targetId));
        contentLikeDao.delete(new LambdaQueryWrapper<ContentLikeDO>()
                .eq(ContentLikeDO::getFamilyId, familyId)
                .eq(ContentLikeDO::getTargetType, targetType)
                .eq(ContentLikeDO::getTargetId, targetId));
    }

    @Override
    public LikeStateVO toggleLike(Long familyId, LikeToggleDTO dto, Long userId) {
        validateTargetType(dto.getTargetType());
        validateTarget(familyId, dto.getTargetType(), dto.getTargetId());
        ContentLikeDO existing = contentLikeDao.selectOne(new LambdaQueryWrapper<ContentLikeDO>()
                .eq(ContentLikeDO::getTargetType, dto.getTargetType())
                .eq(ContentLikeDO::getTargetId, dto.getTargetId())
                .eq(ContentLikeDO::getUserId, userId));
        if (existing != null) {
            contentLikeDao.deleteById(existing.getId());
        } else {
            ContentLikeDO like = new ContentLikeDO();
            like.setFamilyId(familyId);
            like.setTargetType(dto.getTargetType());
            like.setTargetId(dto.getTargetId());
            like.setUserId(userId);
            contentLikeDao.insert(like);
        }
        return likeState(familyId, dto.getTargetType(), dto.getTargetId(), userId);
    }

    @Override
    public LikeStateVO likeState(Long familyId, String targetType, Long targetId, Long userId) {
        Long count = contentLikeDao.selectCount(new LambdaQueryWrapper<ContentLikeDO>()
                .eq(ContentLikeDO::getTargetType, targetType)
                .eq(ContentLikeDO::getTargetId, targetId));
        Long liked = contentLikeDao.selectCount(new LambdaQueryWrapper<ContentLikeDO>()
                .eq(ContentLikeDO::getTargetType, targetType)
                .eq(ContentLikeDO::getTargetId, targetId)
                .eq(ContentLikeDO::getUserId, userId));
        return LikeStateVO.builder().liked(liked > 0).count(count).build();
    }

    @Override
    public List<LikeBatchVO> batchLikeState(Long familyId, String targetType, List<Long> targetIds, Long userId) {
        if (targetIds == null || targetIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<ContentLikeDO> likes = contentLikeDao.selectList(new LambdaQueryWrapper<ContentLikeDO>()
                .eq(ContentLikeDO::getTargetType, targetType)
                .in(ContentLikeDO::getTargetId, targetIds));
        Map<Long, List<ContentLikeDO>> byTarget = likes.stream()
                .collect(Collectors.groupingBy(ContentLikeDO::getTargetId));
        return targetIds.stream()
                .map(targetId -> {
                    List<ContentLikeDO> list = byTarget.getOrDefault(targetId, Collections.emptyList());
                    boolean liked = list.stream().anyMatch(l -> l.getUserId().equals(userId));
                    return LikeBatchVO.builder()
                            .targetId(targetId)
                            .liked(liked)
                            .count((long) list.size())
                            .build();
                })
                .toList();
    }

    private Map<Long, UserDO> loadUsers(List<CommentDO>... commentGroups) {
        Set<Long> userIds = new java.util.HashSet<>();
        for (List<CommentDO> group : commentGroups) {
            group.forEach(c -> userIds.add(c.getUserId()));
        }
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userDao.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(UserDO::getId, Function.identity()));
    }

    /** 匿名化昵称：已注销用户显示兜底名 */
    private String nicknameOf(UserDO user) {
        return user != null && user.getNickname() != null ? user.getNickname() : "已注销用户";
    }

    private CommentVO toVO(CommentDO comment, Map<Long, UserDO> userMap,
                           Long replyCount, List<CommentVO> replies) {
        UserDO user = userMap.get(comment.getUserId());
        return CommentVO.builder()
                .id(comment.getId())
                .targetType(comment.getTargetType())
                .targetId(comment.getTargetId())
                .userId(comment.getUserId())
                .parentId(comment.getParentId())
                .rootId(comment.getRootId())
                .nickname(nicknameOf(user))
                .avatarUrl(user != null ? user.getAvatarUrl() : null)
                .content(comment.getContent())
                .createdAt(comment.getCreatedAt())
                .replyCount(replyCount)
                .replies(replies)
                .build();
    }

    private void validateTargetType(String targetType) {
        if (!ALLOWED_TARGET_TYPES.contains(targetType)) {
            throw new BizException(ResultCode.PARAM_ERROR, "不支持的互动目标类型");
        }
    }

    private void validateTarget(Long familyId, String targetType, Long targetId) {
        if ("timeline_event".equals(targetType)) {
            TimelineEventDO event = timelineEventDao.selectById(targetId);
            if (event == null || !familyId.equals(event.getFamilyId())) {
                throw new BizException(ResultCode.CONTENT_NOT_FOUND, "事件不存在");
            }
        } else {
            MuseumItemDO item = museumItemDao.selectById(targetId);
            if (item == null || !familyId.equals(item.getFamilyId())) {
                throw new BizException(ResultCode.CONTENT_NOT_FOUND, "藏品不存在");
            }
        }
    }
}
