package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.PageResult;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.SensitiveWordChecker;
import com.family.heritage.common.SortYearHelper;
import com.family.heritage.dao.ContentEditProposalDao;
import com.family.heritage.dao.FamilyHistoryDao;
import com.family.heritage.dao.MuseumItemDao;
import com.family.heritage.dao.MuseumMediaDao;
import com.family.heritage.dao.TimelineEventDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.entity.ContentEditProposalDO;
import com.family.heritage.entity.FamilyHistoryDO;
import com.family.heritage.entity.MuseumItemDO;
import com.family.heritage.entity.MuseumMediaDO;
import com.family.heritage.entity.TimelineEventDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.service.NotificationService;
import com.family.heritage.service.InteractionService;
import com.family.heritage.service.ProposalService;
import com.family.heritage.service.StorageService;
import com.family.heritage.vo.ProposalVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 通用编辑提案服务实现
 * 新增投稿走业务表 PENDING 行；修改/删除走提案表，审核通过后事务内应用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProposalServiceImpl implements ProposalService {

    private static final String TARGET_TIMELINE = "timeline_event";
    private static final String TARGET_HISTORY = "family_history";
    private static final String TARGET_MUSEUM = "museum_item";
    private static final String ACTION_UPDATE = "UPDATE";
    private static final String ACTION_DELETE = "DELETE";
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String ACTION_APPROVE = "APPROVE";
    /** 藏品类型白名单（与 MuseumServiceImpl 直改路径口径一致） */
    private static final java.util.Set<String> ALLOWED_MUSEUM_TYPES =
            java.util.Set.of("photo", "scan", "letter", "object", "audio", "video", "other");

    private final ContentEditProposalDao proposalDao;
    private final TimelineEventDao timelineEventDao;
    private final FamilyHistoryDao familyHistoryDao;
    private final MuseumItemDao museumItemDao;
    private final MuseumMediaDao museumMediaDao;
    private final UserDao userDao;
    private final NotificationService notificationService;
    private final StorageService storageService;
    private final InteractionService interactionService;
    private final ObjectMapper objectMapper;

    @Override
    public void submitUpdate(Long familyId, String targetType, Long targetId, Map<String, Object> proposedData, Long userId) {
        // 敏感词兜底过滤：提案数据中的字符串字段（标题/内容等）
        SensitiveWordChecker.check(proposedData.values().stream()
                .filter(v -> v instanceof String)
                .map(String::valueOf)
                .toArray(String[]::new));
        ContentEditProposalDO proposal = new ContentEditProposalDO();
        proposal.setFamilyId(familyId);
        proposal.setTargetType(targetType);
        proposal.setTargetId(targetId);
        proposal.setAction(ACTION_UPDATE);
        proposal.setProposedData(writeJson(proposedData));
        proposal.setUserId(userId);
        proposal.setStatus(STATUS_PENDING);
        proposalDao.insert(proposal);
        notificationService.notifyFamilyAdmins(familyId, "SUBMIT_PENDING", "收到新的修改提案",
                "有成员提交了内容修改提案，请前往审核中心处理。", targetType, targetId);
    }

    @Override
    public void submitDelete(Long familyId, String targetType, Long targetId, Long userId) {
        ContentEditProposalDO proposal = new ContentEditProposalDO();
        proposal.setFamilyId(familyId);
        proposal.setTargetType(targetType);
        proposal.setTargetId(targetId);
        proposal.setAction(ACTION_DELETE);
        proposal.setProposedData("{}");
        proposal.setUserId(userId);
        proposal.setStatus(STATUS_PENDING);
        proposalDao.insert(proposal);
        notificationService.notifyFamilyAdmins(familyId, "SUBMIT_PENDING", "收到新的删除提案",
                "有成员提交了内容删除提案，请前往审核中心处理。", targetType, targetId);
    }

    @Override
    public PageResult<ProposalVO> list(Long familyId, String status, long pageNo, long pageSize) {
        Page<ContentEditProposalDO> page = proposalDao.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<ContentEditProposalDO>()
                        .eq(ContentEditProposalDO::getFamilyId, familyId)
                        .eq(StringUtils.hasText(status), ContentEditProposalDO::getStatus, status)
                        .orderByDesc(ContentEditProposalDO::getId));
        List<Long> userIds = page.getRecords().stream().map(ContentEditProposalDO::getUserId).distinct().toList();
        Map<Long, String> userNicknameMap = userIds.isEmpty() ? Collections.emptyMap()
                : userDao.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(UserDO::getId, UserDO::getNickname));
        List<ProposalVO> list = page.getRecords().stream()
                .map(p -> {
                    Map<String, Object> current = buildCurrentSnapshot(p);
                    return ProposalVO.builder()
                            .id(p.getId())
                            .targetType(p.getTargetType())
                            .targetId(p.getTargetId())
                            .targetTitle(current.get("title") != null ? String.valueOf(current.get("title")) : null)
                            .action(p.getAction())
                            .userId(p.getUserId())
                            .userNickname(userNicknameMap.get(p.getUserId()))
                            .status(p.getStatus())
                            .reviewComment(p.getReviewComment())
                            .createdAt(p.getCreatedAt())
                            .proposedData(ACTION_UPDATE.equals(p.getAction()) ? p.getProposedData() : null)
                            .currentData(writeJsonQuiet(current))
                            .build();
                })
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long familyId, Long proposalId, String action, String comment, Long reviewerId) {
        ContentEditProposalDO proposal = proposalDao.selectById(proposalId);
        if (proposal == null || !familyId.equals(proposal.getFamilyId())) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "提案不存在");
        }
        if (!STATUS_PENDING.equals(proposal.getStatus())) {
            throw new BizException(ResultCode.ALREADY_REVIEWED);
        }
        if (ACTION_APPROVE.equals(action)) {
            applyProposal(proposal);
            proposal.setStatus(STATUS_APPROVED);
            notificationService.notifyUser(proposal.getUserId(), proposal.getFamilyId(), "SUBMIT_APPROVED", "你的修改提案已通过",
                    "你的内容修改已生效。", proposal.getTargetType(), proposal.getTargetId());
        } else {
            proposal.setStatus(STATUS_REJECTED);
            // 拒绝意见落库 review_comment 列（通过时忽略该参数）
            proposal.setReviewComment(comment);
            notificationService.notifyUser(proposal.getUserId(), proposal.getFamilyId(), "SUBMIT_REJECTED", "你的修改提案未通过",
                    StringUtils.hasText(comment) ? "审核意见：" + comment : "很遗憾，你的修改提案未通过审核。",
                    proposal.getTargetType(), proposal.getTargetId());
        }
        proposal.setReviewerId(reviewerId);
        proposal.setReviewedAt(LocalDateTime.now());
        proposalDao.updateById(proposal);
        // 审核完成，清除管理员侧"收到提案"通知（家族史编辑会同时产生两条同 target 通知，一并清除）
        notificationService.markTargetRead("SUBMIT_PENDING", proposal.getTargetType(), proposal.getTargetId());
    }

    // ---------------- 提案应用（审核通过后生效） ----------------

    private void applyProposal(ContentEditProposalDO proposal) {
        switch (proposal.getTargetType()) {
            case TARGET_TIMELINE -> applyTimeline(proposal);
            case TARGET_HISTORY -> applyHistory(proposal);
            case TARGET_MUSEUM -> applyMuseum(proposal);
            default -> throw new BizException(ResultCode.CONTENT_NOT_FOUND, "未知的提案目标类型");
        }
    }

    private void applyTimeline(ContentEditProposalDO proposal) {
        TimelineEventDO event = timelineEventDao.selectById(proposal.getTargetId());
        if (event == null) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "事件已不存在");
        }
        if (ACTION_DELETE.equals(proposal.getAction())) {
            // 物理删除事件前先清理关联评论点赞与封面文件，避免残留孤儿数据
            interactionService.deleteInteractions(proposal.getFamilyId(), "timeline_event", proposal.getTargetId());
            if (StringUtils.hasText(event.getCoverKey())) {
                try {
                    storageService.delete(event.getCoverKey());
                } catch (Exception e) {
                    log.warn("提案删除事件清理封面失败: coverKey={}", event.getCoverKey(), e);
                }
            }
            timelineEventDao.deleteById(proposal.getTargetId());
            return;
        }
        Map<String, Object> data = readJson(proposal.getProposedData());
        event.setHouseholdId(toLong(data.get("householdId")));
        event.setTitle((String) data.get("title"));
        event.setContent((String) data.get("content"));
        String eventDateDesc = (String) data.get("eventDateDesc");
        String endDateDesc = (String) data.get("endDateDesc");
        event.setEventDateDesc(eventDateDesc);
        event.setEndDateDesc(endDateDesc);
        // sort_year 自动提取：与投稿路径一致，文本年份优先
        Integer derived = SortYearHelper.extractYear(eventDateDesc);
        if (derived == null) {
            derived = SortYearHelper.extractYear(endDateDesc);
        }
        event.setSortYear(derived != null ? derived : toInteger(data.get("sortYear")));
        event.setCategory((String) data.get("category"));
        event.setTags((String) data.get("tags"));
        timelineEventDao.updateById(event);
    }

    private void applyHistory(ContentEditProposalDO proposal) {
        FamilyHistoryDO history = familyHistoryDao.selectById(proposal.getTargetId());
        if (history == null) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "家族历史文档不存在");
        }
        Map<String, Object> data = readJson(proposal.getProposedData());
        history.setTitle((String) data.get("title"));
        history.setContent((String) data.get("content"));
        history.setVersion(history.getVersion() + 1);
        history.setUpdatedBy(proposal.getUserId());
        familyHistoryDao.updateById(history);
    }

    private void applyMuseum(ContentEditProposalDO proposal) {
        MuseumItemDO item = museumItemDao.selectById(proposal.getTargetId());
        if (item == null) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "藏品已不存在");
        }
        if (ACTION_DELETE.equals(proposal.getAction())) {
            deleteItemWithMedia(item);
            return;
        }
        Map<String, Object> data = readJson(proposal.getProposedData());
        item.setHouseholdId(toLong(data.get("householdId")));
        // type 白名单校验：提案数据可能被篡改，落库前兜底校验（与直改路径口径一致）
        String type = (String) data.get("type");
        if (type == null || !ALLOWED_MUSEUM_TYPES.contains(type)) {
            throw new BizException(ResultCode.PARAM_ERROR, "不支持的藏品类型");
        }
        item.setType(type);
        item.setTitle((String) data.get("title"));
        item.setDescription((String) data.get("description"));
        item.setSortYear(toInteger(data.get("sortYear")));
        item.setTags((String) data.get("tags"));
        museumItemDao.updateById(item);
    }

    private void deleteItemWithMedia(MuseumItemDO item) {
        // 级联清理藏品关联的评论与点赞（调用方 review 事务内，保证原子性）
        interactionService.deleteInteractions(item.getFamilyId(), "museum_item", item.getId());
        // 物理删除藏品前先清理媒体文件与封面，避免存储残留孤儿文件（失败仅告警，不阻断删除）
        List<MuseumMediaDO> mediaList = museumMediaDao.selectList(new LambdaQueryWrapper<MuseumMediaDO>()
                .eq(MuseumMediaDO::getItemId, item.getId()));
        for (MuseumMediaDO media : mediaList) {
            try {
                storageService.delete(media.getStorageKey());
            } catch (Exception e) {
                log.warn("存储文件删除失败: key={}", media.getStorageKey(), e);
            }
        }
        if (StringUtils.hasText(item.getCoverKey())) {
            try {
                storageService.delete(item.getCoverKey());
            } catch (Exception e) {
                log.warn("封面文件删除失败: key={}", item.getCoverKey(), e);
            }
        }
        museumMediaDao.delete(new LambdaQueryWrapper<MuseumMediaDO>()
                .eq(MuseumMediaDO::getItemId, item.getId()));
        museumItemDao.deleteById(item.getId());
    }

    // ---------------- 快照（审核详情对比用） ----------------

    /**
     * 目标内容当前线上快照：仅取内容字段（与提案 proposedData 的字段对齐），目标已删除/异常返回空 Map。
     */
    private Map<String, Object> buildCurrentSnapshot(ContentEditProposalDO proposal) {
        try {
            return switch (proposal.getTargetType()) {
                case TARGET_TIMELINE -> {
                    TimelineEventDO e = timelineEventDao.selectById(proposal.getTargetId());
                    if (e == null) {
                        yield Map.of();
                    }
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("title", e.getTitle());
                    m.put("content", e.getContent());
                    m.put("eventDateDesc", e.getEventDateDesc());
                    m.put("endDateDesc", e.getEndDateDesc());
                    m.put("category", e.getCategory());
                    m.put("tags", e.getTags());
                    m.put("sortYear", e.getSortYear());
                    yield m;
                }
                case TARGET_HISTORY -> {
                    FamilyHistoryDO h = familyHistoryDao.selectById(proposal.getTargetId());
                    if (h == null) {
                        yield Map.of();
                    }
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("title", h.getTitle());
                    m.put("content", h.getContent());
                    yield m;
                }
                case TARGET_MUSEUM -> {
                    MuseumItemDO i = museumItemDao.selectById(proposal.getTargetId());
                    if (i == null) {
                        yield Map.of();
                    }
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("title", i.getTitle());
                    m.put("type", i.getType());
                    m.put("description", i.getDescription());
                    m.put("sortYear", i.getSortYear());
                    m.put("tags", i.getTags());
                    yield m;
                }
                default -> Map.of();
            };
        } catch (Exception e) {
            log.warn("构建提案当前快照失败 proposalId={}", proposal.getId(), e);
            return Map.of();
        }
    }

    private String writeJsonQuiet(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String writeJson(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            throw new BizException(ResultCode.SERVER_ERROR, "提案数据序列化失败");
        }
    }

    private Map<String, Object> readJson(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            throw new BizException(ResultCode.SERVER_ERROR, "提案数据解析失败");
        }
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        return ((Number) value).longValue();
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        return ((Number) value).intValue();
    }
}
