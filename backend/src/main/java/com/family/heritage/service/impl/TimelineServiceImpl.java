package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.PageResult;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.RoleType;
import com.family.heritage.common.SensitiveWordChecker;
import com.family.heritage.common.SortYearHelper;
import com.family.heritage.dao.HouseholdDao;
import com.family.heritage.dao.TimelineEventDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.dto.TimelineEventSaveDTO;
import com.family.heritage.entity.HouseholdDO;
import com.family.heritage.entity.TimelineEventDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.security.CurrentFamilyContext;
import com.family.heritage.service.NotificationService;
import com.family.heritage.service.InteractionService;
import com.family.heritage.service.ProposalService;
import com.family.heritage.service.StorageService;
import org.springframework.transaction.annotation.Transactional;
import com.family.heritage.service.TimelineService;
import com.family.heritage.vo.TimelineEventVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 家族时间轴服务实现
 */
@Service
@RequiredArgsConstructor
public class TimelineServiceImpl implements TimelineService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String ACTION_APPROVE = "APPROVE";

    private final TimelineEventDao timelineEventDao;
    private final HouseholdDao householdDao;
    private final UserDao userDao;
    private final NotificationService notificationService;
    private final ProposalService proposalService;
    private final StorageService storageService;
    private final InteractionService interactionService;
    private final ObjectMapper objectMapper;

    @Override
    public PageResult<TimelineEventVO> list(Long familyId, Long householdId, Integer year,
                                            long pageNo, long pageSize) {
        LambdaQueryWrapper<TimelineEventDO> wrapper = new LambdaQueryWrapper<TimelineEventDO>()
                .eq(TimelineEventDO::getFamilyId, familyId)
                .eq(TimelineEventDO::getStatus, STATUS_APPROVED)
                .eq(householdId != null, TimelineEventDO::getHouseholdId, householdId)
                .eq(year != null, TimelineEventDO::getSortYear, year)
                .orderByDesc(TimelineEventDO::getSortYear)
                .orderByDesc(TimelineEventDO::getId);
        Page<TimelineEventDO> page = timelineEventDao.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return assemble(page);
    }

    @Override
    public List<Integer> listYears(Long familyId) {
        // 仅取 sort_year 列（DISTINCT），供前端年份锚点导航
        List<Object> rows = timelineEventDao.selectObjs(new QueryWrapper<TimelineEventDO>()
                .select("DISTINCT sort_year")
                .eq("family_id", familyId)
                .eq("status", STATUS_APPROVED)
                .isNotNull("sort_year")
                .orderByDesc("sort_year"));
        return rows.stream()
                .filter(Objects::nonNull)
                .map(v -> ((Number) v).intValue())
                .toList();
    }

    @Override
    public PageResult<TimelineEventVO> listPending(Long familyId, String status, long pageNo, long pageSize) {
        // 状态白名单；ALL 表示全部，缺省 PENDING
        String st = (status == null || status.isBlank()) ? STATUS_PENDING : status;
        if (!"ALL".equals(st) && !Set.of("PENDING", "APPROVED", "REJECTED").contains(st)) {
            throw new BizException(ResultCode.PARAM_ERROR, "不支持的审核状态");
        }
        LambdaQueryWrapper<TimelineEventDO> wrapper = new LambdaQueryWrapper<TimelineEventDO>()
                .eq(TimelineEventDO::getFamilyId, familyId)
                .orderByDesc(TimelineEventDO::getId);
        if (!"ALL".equals(st)) {
            wrapper.eq(TimelineEventDO::getStatus, st);
        }
        Page<TimelineEventDO> page = timelineEventDao.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return assemble(page);
    }

    @Override
    public PageResult<TimelineEventVO> listMine(Long userId, long pageNo, long pageSize) {
        Page<TimelineEventDO> page = timelineEventDao.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<TimelineEventDO>()
                        .eq(TimelineEventDO::getSubmitterId, userId)
                        .orderByDesc(TimelineEventDO::getId));
        return assemble(page);
    }

    @Override
    public TimelineEventVO submit(Long familyId, TimelineEventSaveDTO dto, Long userId) {
        // 敏感词兜底过滤（标题/内容/标签）
        SensitiveWordChecker.check(dto.getTitle(), dto.getContent(), dto.getTags());
        validateHousehold(familyId, dto.getHouseholdId());
        TimelineEventDO event = new TimelineEventDO();
        event.setFamilyId(familyId);
        applyFields(event, dto);
        event.setStatus(STATUS_PENDING);
        event.setSubmitterId(userId);
        timelineEventDao.insert(event);
        notificationService.notifyFamilyAdmins(familyId, "SUBMIT_PENDING", "收到新的时间轴投稿",
                "有成员投稿了时间轴事件「" + event.getTitle() + "」，请前往审核中心处理。", "timeline_event", event.getId());
        return buildVO(event, null);
    }

    @Override
    public void review(Long familyId, Long eventId, String action, String comment, Long reviewerId) {
        TimelineEventDO event = getEvent(familyId, eventId);
        if (!STATUS_PENDING.equals(event.getStatus())) {
            throw new BizException(ResultCode.ALREADY_REVIEWED);
        }
        if (ACTION_APPROVE.equals(action)) {
            event.setStatus(STATUS_APPROVED);
            notificationService.notifyUser(event.getSubmitterId(), familyId, "SUBMIT_APPROVED", "时间轴投稿已通过",
                    "你投稿的「" + event.getTitle() + "」已审核通过并展示。", "timeline_event", eventId);
        } else {
            event.setStatus(STATUS_REJECTED);
            // 拒绝意见落库 review_comment 列（通过时忽略该参数）
            event.setReviewComment(comment);
            notificationService.notifyUser(event.getSubmitterId(), familyId, "SUBMIT_REJECTED", "时间轴投稿未通过",
                    StringUtils.hasText(comment) ? "审核意见：" + comment : "很遗憾，你投稿的「" + event.getTitle() + "」未通过审核。",
                    "timeline_event", eventId);
        }
        event.setReviewerId(reviewerId);
        event.setReviewedAt(LocalDateTime.now());
        timelineEventDao.updateById(event);
        // 审核完成，清除管理员侧"收到新投稿"通知
        notificationService.markTargetRead("SUBMIT_PENDING", "timeline_event", eventId);
    }

    @Override
    public TimelineEventVO update(Long familyId, Long eventId, TimelineEventSaveDTO dto, Long userId) {
        // 敏感词兜底过滤（管理员直改与提案两条路径共用同一 DTO）
        SensitiveWordChecker.check(dto.getTitle(), dto.getContent(), dto.getTags());
        TimelineEventDO event = getEvent(familyId, eventId);
        validateHousehold(familyId, dto.getHouseholdId());
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        if (ctx != null && ctx.role() == RoleType.FAMILY_ADMIN) {
            // 家族管理员直接修改
            applyFields(event, dto);
            timelineEventDao.updateById(event);
            return buildVO(event, null);
        }
        // 其他成员：提交修改提案，审核通过后生效
        proposalService.submitUpdate(familyId, "timeline_event", eventId,
                objectMapper.convertValue(dto, Map.class), userId);
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long familyId, Long eventId, Long userId) {
        TimelineEventDO event = getEvent(familyId, eventId);
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        if (ctx != null && ctx.role() == RoleType.FAMILY_ADMIN) {
            // 级联清理事件关联的评论与点赞（与事件删除同事务，保证原子性）
            interactionService.deleteInteractions(familyId, "timeline_event", eventId);
            timelineEventDao.deleteById(eventId);
            // 物理删除事件时顺带清理封面文件（存储删除失败仅告警，不影响事务）
            if (StringUtils.hasText(event.getCoverKey())) {
                storageService.delete(event.getCoverKey());
            }
            return;
        }
        proposalService.submitDelete(familyId, "timeline_event", eventId, userId);
    }

    // ---------------- 私有辅助 ----------------

    private TimelineEventDO getEvent(Long familyId, Long eventId) {
        TimelineEventDO event = timelineEventDao.selectById(eventId);
        if (event == null || !familyId.equals(event.getFamilyId())) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "事件不存在");
        }
        return event;
    }

    private void validateHousehold(Long familyId, Long householdId) {
        if (householdId == null) {
            return;
        }
        HouseholdDO household = householdDao.selectById(householdId);
        if (household == null || !familyId.equals(household.getFamilyId())) {
            throw new BizException(ResultCode.HOUSEHOLD_NOT_FOUND);
        }
    }

    /**
     * 文件 key 归属校验：非空时必须位于本家族目录（Family/{familyId}/...），防止跨家族引用他人文件
     */
    private void checkKeyOwned(String key, Long familyId) {
        if (!StringUtils.hasText(key)) {
            return;
        }
        if (!key.startsWith(StorageService.FAMILY_ROOT_DIR + "/" + familyId + "/")) {
            throw new BizException(ResultCode.PARAM_ERROR, "文件不属于本家族");
        }
    }

    private void applyFields(TimelineEventDO event, TimelineEventSaveDTO dto) {
        // 封面 key 归属校验：防止引用其他家族的存储文件
        checkKeyOwned(dto.getCoverKey(), event.getFamilyId());
        event.setHouseholdId(dto.getHouseholdId());
        event.setTitle(dto.getTitle());
        event.setContent(dto.getContent());
        event.setEventDateDesc(dto.getEventDateDesc());
        event.setEndDateDesc(dto.getEndDateDesc());
        // sort_year 自动提取：时间描述文本中的年份优先，避免手填缺漏错漏
        event.setSortYear(deriveSortYear(dto.getEventDateDesc(), dto.getEndDateDesc(), dto.getSortYear()));
        event.setCategory(dto.getCategory());
        event.setTags(dto.getTags());
        event.setCoverKey(dto.getCoverKey());
    }

    /**
     * sort_year 自动提取：开始时间描述 → 结束时间描述 → 手填值
     */
    private Integer deriveSortYear(String eventDateDesc, String endDateDesc, Integer manual) {
        Integer year = SortYearHelper.extractYear(eventDateDesc);
        if (year == null) {
            year = SortYearHelper.extractYear(endDateDesc);
        }
        return year != null ? year : manual;
    }

    private PageResult<TimelineEventVO> assemble(Page<TimelineEventDO> page) {
        List<Long> householdIds = page.getRecords().stream().map(TimelineEventDO::getHouseholdId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> householdMap = householdIds.isEmpty() ? Collections.emptyMap()
                : householdDao.selectBatchIds(householdIds).stream()
                        .collect(Collectors.toMap(HouseholdDO::getId, HouseholdDO::getName));
        List<Long> submitterIds = page.getRecords().stream().map(TimelineEventDO::getSubmitterId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> userMap = submitterIds.isEmpty() ? Collections.emptyMap()
                : userDao.selectBatchIds(submitterIds).stream()
                        .collect(Collectors.toMap(UserDO::getId, UserDO::getNickname));
        List<TimelineEventVO> list = page.getRecords().stream()
                .map(e -> buildVO(e, householdMap.get(e.getHouseholdId())).toBuilder()
                        .submitterName(e.getSubmitterId() == null ? null : userMap.get(e.getSubmitterId()))
                        .build())
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private TimelineEventVO buildVO(TimelineEventDO event, String householdName) {
        return TimelineEventVO.builder()
                .id(event.getId())
                .householdId(event.getHouseholdId())
                .householdName(householdName)
                .title(event.getTitle())
                .content(event.getContent())
                .eventDateDesc(event.getEventDateDesc())
                .endDateDesc(event.getEndDateDesc())
                .sortYear(event.getSortYear())
                .category(event.getCategory())
                .tags(event.getTags())
                .coverKey(event.getCoverKey())
                .coverUrl(StringUtils.hasText(event.getCoverKey())
                        ? storageService.getAccessUrl(event.getCoverKey()) : null)
                .status(event.getStatus())
                .reviewComment(event.getReviewComment())
                .createdAt(event.getCreatedAt())
                .build();
    }
}
