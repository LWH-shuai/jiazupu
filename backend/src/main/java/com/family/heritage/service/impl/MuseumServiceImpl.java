package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.PageResult;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.RoleType;
import com.family.heritage.common.SensitiveWordChecker;
import com.family.heritage.dao.HouseholdDao;
import com.family.heritage.dao.MuseumItemDao;
import com.family.heritage.dao.MuseumMediaDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.dto.MediaInputDTO;
import com.family.heritage.dto.MuseumItemSaveDTO;
import com.family.heritage.entity.HouseholdDO;
import com.family.heritage.entity.MuseumItemDO;
import com.family.heritage.entity.MuseumMediaDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.security.CurrentFamilyContext;
import com.family.heritage.service.MuseumService;
import com.family.heritage.service.NotificationService;
import com.family.heritage.service.InteractionService;
import com.family.heritage.service.ProposalService;
import com.family.heritage.service.StorageService;
import com.family.heritage.vo.MuseumItemVO;
import com.family.heritage.vo.MuseumMediaVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 家史博物馆服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MuseumServiceImpl implements MuseumService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String ACTION_APPROVE = "APPROVE";
    private static final Set<String> ALLOWED_TYPES = Set.of("photo", "scan", "letter", "object", "audio", "video", "other");

    private final MuseumItemDao museumItemDao;
    private final MuseumMediaDao museumMediaDao;
    private final HouseholdDao householdDao;
    private final UserDao userDao;
    private final StorageService storageService;
    private final NotificationService notificationService;
    private final ProposalService proposalService;
    private final InteractionService interactionService;
    private final ObjectMapper objectMapper;

    @Override
    public PageResult<MuseumItemVO> list(Long familyId, String type, Long householdId, Integer year,
                                         long pageNo, long pageSize) {
        LambdaQueryWrapper<MuseumItemDO> wrapper = new LambdaQueryWrapper<MuseumItemDO>()
                .eq(MuseumItemDO::getFamilyId, familyId)
                .eq(MuseumItemDO::getStatus, STATUS_APPROVED)
                .eq(StringUtils.hasText(type), MuseumItemDO::getType, type)
                .eq(householdId != null, MuseumItemDO::getHouseholdId, householdId)
                .eq(year != null, MuseumItemDO::getSortYear, year)
                .orderByDesc(MuseumItemDO::getId);
        Page<MuseumItemDO> page = museumItemDao.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return assemble(page);
    }

    @Override
    public PageResult<MuseumItemVO> listPending(Long familyId, String status, long pageNo, long pageSize) {
        // 状态白名单；ALL 表示全部，缺省 PENDING
        String st = (status == null || status.isBlank()) ? STATUS_PENDING : status;
        if (!"ALL".equals(st) && !Set.of("PENDING", "APPROVED", "REJECTED").contains(st)) {
            throw new BizException(ResultCode.PARAM_ERROR, "不支持的审核状态");
        }
        LambdaQueryWrapper<MuseumItemDO> wrapper = new LambdaQueryWrapper<MuseumItemDO>()
                .eq(MuseumItemDO::getFamilyId, familyId)
                .orderByDesc(MuseumItemDO::getId);
        if (!"ALL".equals(st)) {
            wrapper.eq(MuseumItemDO::getStatus, st);
        }
        Page<MuseumItemDO> page = museumItemDao.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return assemble(page);
    }

    @Override
    public PageResult<MuseumItemVO> listMine(Long userId, long pageNo, long pageSize) {
        Page<MuseumItemDO> page = museumItemDao.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<MuseumItemDO>()
                        .eq(MuseumItemDO::getSubmitterId, userId)
                        .orderByDesc(MuseumItemDO::getId));
        return assemble(page);
    }

    @Override
    public MuseumItemVO getDetail(Long familyId, Long itemId) {
        MuseumItemDO item = museumItemDao.selectById(itemId);
        if (item == null || !familyId.equals(item.getFamilyId())) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "藏品不存在");
        }
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        if (!STATUS_APPROVED.equals(item.getStatus()) && (ctx == null || ctx.role() != RoleType.FAMILY_ADMIN)) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "藏品不存在");
        }
        // 浏览数原子 +1（同步更新内存对象，返回最新值）
        museumItemDao.update(null, Wrappers.lambdaUpdate(MuseumItemDO.class)
                .eq(MuseumItemDO::getId, itemId)
                .setSql("view_count = view_count + 1"));
        item.setViewCount(item.getViewCount() + 1);
        return assembleOne(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MuseumItemVO submit(Long familyId, MuseumItemSaveDTO dto, Long userId) {
        if (!ALLOWED_TYPES.contains(dto.getType())) {
            throw new BizException(ResultCode.PARAM_ERROR, "不支持的藏品类型");
        }
        // 敏感词兜底过滤（名称/描述/标签）
        SensitiveWordChecker.check(dto.getTitle(), dto.getDescription(), dto.getTags());
        validateHousehold(familyId, dto.getHouseholdId());
        MuseumItemDO item = new MuseumItemDO();
        item.setFamilyId(familyId);
        applyFields(item, dto, dto.getStorageKeys());
        item.setStatus(STATUS_PENDING);
        item.setSubmitterId(userId);
        item.setViewCount(0);
        museumItemDao.insert(item);
        saveMedia(item.getId(), familyId, dto.getMedia());
        notificationService.notifyFamilyAdmins(familyId, "SUBMIT_PENDING", "收到新的博物馆投稿",
                "有成员投稿了藏品「" + item.getTitle() + "」，请前往审核中心处理。", "museum_item", item.getId());
        return assembleOne(item);
    }

    @Override
    public void review(Long familyId, Long itemId, String action, String comment, Long reviewerId) {
        MuseumItemDO item = getItem(familyId, itemId);
        if (!STATUS_PENDING.equals(item.getStatus())) {
            throw new BizException(ResultCode.ALREADY_REVIEWED);
        }
        if (ACTION_APPROVE.equals(action)) {
            item.setStatus(STATUS_APPROVED);
            notificationService.notifyUser(item.getSubmitterId(), familyId, "SUBMIT_APPROVED", "博物馆投稿已通过",
                    "你投稿的藏品「" + item.getTitle() + "」已收录展示。", "museum_item", itemId);
        } else {
            item.setStatus(STATUS_REJECTED);
            // 拒绝意见落库 review_comment 列（通过时忽略该参数）
            item.setReviewComment(comment);
            notificationService.notifyUser(item.getSubmitterId(), familyId, "SUBMIT_REJECTED", "博物馆投稿未通过",
                    StringUtils.hasText(comment) ? "审核意见：" + comment : "很遗憾，你投稿的藏品「" + item.getTitle() + "」未通过审核。",
                    "museum_item", itemId);
        }
        item.setReviewerId(reviewerId);
        item.setReviewedAt(LocalDateTime.now());
        museumItemDao.updateById(item);
        // 审核完成，清除管理员侧"收到新投稿"通知
        notificationService.markTargetRead("SUBMIT_PENDING", "museum_item", itemId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MuseumItemVO update(Long familyId, Long itemId, MuseumItemSaveDTO dto, Long userId) {
        // 敏感词兜底过滤（管理员直改与提案两条路径共用同一 DTO）
        SensitiveWordChecker.check(dto.getTitle(), dto.getDescription(), dto.getTags());
        MuseumItemDO item = getItem(familyId, itemId);
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        if (ctx != null && ctx.role() == RoleType.FAMILY_ADMIN) {
            if (!ALLOWED_TYPES.contains(dto.getType())) {
                throw new BizException(ResultCode.PARAM_ERROR, "不支持的藏品类型");
            }
            validateHousehold(familyId, dto.getHouseholdId());
            applyFields(item, dto, dto.getStorageKeys());
            museumItemDao.updateById(item);
            // 允许追加媒体文件
            if (dto.getMedia() != null && !dto.getMedia().isEmpty()) {
                saveMedia(itemId, familyId, dto.getMedia());
            }
            return assembleOne(item);
        }
        proposalService.submitUpdate(familyId, "museum_item", itemId,
                objectMapper.convertValue(dto, Map.class), userId);
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long familyId, Long itemId, Long userId) {
        MuseumItemDO item = getItem(familyId, itemId);
        CurrentFamilyContext.FamilyContext ctx = CurrentFamilyContext.get();
        if (ctx != null && ctx.role() == RoleType.FAMILY_ADMIN) {
            deleteWithMedia(item);
            return;
        }
        proposalService.submitDelete(familyId, "museum_item", itemId, userId);
    }

    // ---------------- 私有辅助 ----------------

    private MuseumItemDO getItem(Long familyId, Long itemId) {
        MuseumItemDO item = museumItemDao.selectById(itemId);
        if (item == null || !familyId.equals(item.getFamilyId())) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "藏品不存在");
        }
        return item;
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

    private void applyFields(MuseumItemDO item, MuseumItemSaveDTO dto, List<String> storageKeys) {
        // 封面 key 归属校验：防止引用其他家族的存储文件
        checkKeyOwned(dto.getCoverKey(), item.getFamilyId());
        item.setHouseholdId(dto.getHouseholdId());
        item.setType(dto.getType());
        item.setTitle(dto.getTitle());
        item.setDescription(dto.getDescription());
        item.setSortYear(dto.getSortYear());
        item.setTags(dto.getTags());
        // 视频封面：仅视频藏品允许设置
        boolean hasVideo = storageKeys != null && storageKeys.stream()
                .anyMatch(k -> "video".equals(resolveFileType(k)));
        if (StringUtils.hasText(dto.getCoverKey())) {
            if (!hasVideo) {
                throw new BizException(ResultCode.PARAM_ERROR, "仅视频藏品可上传封面");
            }
            item.setCoverKey(dto.getCoverKey());
        }
    }

    private void saveMedia(Long itemId, Long familyId, List<MediaInputDTO> mediaList) {
        int order = 0;
        for (MediaInputDTO input : mediaList) {
            // 媒体 key 归属校验：防止引用其他家族的存储文件
            checkKeyOwned(input.getStorageKey(), familyId);
            MuseumMediaDO media = new MuseumMediaDO();
            media.setItemId(itemId);
            media.setStorageKey(input.getStorageKey());
            // 选集标题：去空白，空则存 NULL（展示端用藏品标题+序号兜底）
            media.setTitle(StringUtils.hasText(input.getTitle()) ? input.getTitle().trim() : null);
            media.setFileType(resolveFileType(input.getStorageKey()));
            media.setSortOrder(order++);
            museumMediaDao.insert(media);
        }
    }

    /**
     * 文件类别：优先从 storageKey 的类别段读取（前端上传时显式选择），历史旧 key 兜底按扩展名推断
     */
    private String resolveFileType(String storageKey) {
        String[] parts = storageKey.split("/");
        if (parts.length >= 4 && "Family".equals(parts[0])) {
            return switch (parts[3]) {
                case "image", "video", "audio", "pdf" -> parts[3];
                default -> inferFileType(storageKey);
            };
        }
        return inferFileType(storageKey);
    }

    private String inferFileType(String storageKey) {
        int dotIndex = storageKey.lastIndexOf('.');
        if (dotIndex < 0) {
            return "image";
        }
        String ext = storageKey.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        return switch (ext) {
            case "mp3", "m4a", "wav" -> "audio";
            case "mp4" -> "video";
            case "pdf" -> "pdf";
            default -> "image";
        };
    }

    private void deleteWithMedia(MuseumItemDO item) {
        // 级联清理藏品关联的评论与点赞（调用方 delete 事务内，保证原子性）
        interactionService.deleteInteractions(item.getFamilyId(), "museum_item", item.getId());
        List<MuseumMediaDO> mediaList = museumMediaDao.selectList(new LambdaQueryWrapper<MuseumMediaDO>()
                .eq(MuseumMediaDO::getItemId, item.getId()));
        for (MuseumMediaDO media : mediaList) {
            try {
                storageService.delete(media.getStorageKey());
            } catch (Exception e) {
                log.warn("存储文件删除失败: key={}", media.getStorageKey(), e);
            }
        }
        museumMediaDao.delete(new LambdaQueryWrapper<MuseumMediaDO>().eq(MuseumMediaDO::getItemId, item.getId()));
        // 封面文件一并删除
        if (StringUtils.hasText(item.getCoverKey())) {
            try {
                storageService.delete(item.getCoverKey());
            } catch (Exception e) {
                log.warn("封面文件删除失败: key={}", item.getCoverKey(), e);
            }
        }
        museumItemDao.deleteById(item.getId());
    }

    private PageResult<MuseumItemVO> assemble(Page<MuseumItemDO> page) {
        if (page.getRecords().isEmpty()) {
            return PageResult.of(Collections.emptyList(), page.getTotal(), page.getCurrent(), page.getSize());
        }
        List<Long> itemIds = page.getRecords().stream().map(MuseumItemDO::getId).toList();
        // 媒体批量组装
        List<MuseumMediaDO> allMedia = museumMediaDao.selectList(new LambdaQueryWrapper<MuseumMediaDO>()
                .in(MuseumMediaDO::getItemId, itemIds)
                .orderByAsc(MuseumMediaDO::getSortOrder));
        Map<Long, List<MuseumMediaDO>> mediaByItem = allMedia.stream()
                .collect(Collectors.groupingBy(MuseumMediaDO::getItemId));
        List<Long> householdIds = page.getRecords().stream().map(MuseumItemDO::getHouseholdId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> householdMap = householdIds.isEmpty() ? Collections.emptyMap()
                : householdDao.selectBatchIds(householdIds).stream()
                        .collect(Collectors.toMap(HouseholdDO::getId, HouseholdDO::getName));
        List<Long> submitterIds = page.getRecords().stream().map(MuseumItemDO::getSubmitterId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> userMap = submitterIds.isEmpty() ? Collections.emptyMap()
                : userDao.selectBatchIds(submitterIds).stream()
                        .collect(Collectors.toMap(UserDO::getId, UserDO::getNickname));
        List<MuseumItemVO> list = page.getRecords().stream()
                .map(item -> buildVO(item, mediaByItem.getOrDefault(item.getId(), Collections.emptyList()),
                        householdMap, userMap))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private MuseumItemVO assembleOne(MuseumItemDO item) {
        List<MuseumMediaDO> mediaList = museumMediaDao.selectList(new LambdaQueryWrapper<MuseumMediaDO>()
                .eq(MuseumMediaDO::getItemId, item.getId())
                .orderByAsc(MuseumMediaDO::getSortOrder));
        String householdName = null;
        if (item.getHouseholdId() != null) {
            HouseholdDO household = householdDao.selectById(item.getHouseholdId());
            householdName = household != null ? household.getName() : null;
        }
        String submitterName = null;
        if (item.getSubmitterId() != null) {
            UserDO user = userDao.selectById(item.getSubmitterId());
            submitterName = user != null ? user.getNickname() : null;
        }
        return buildVO(item, mediaList,
                householdName == null ? Collections.emptyMap() : Map.of(item.getHouseholdId(), householdName),
                submitterName == null ? Collections.emptyMap() : Map.of(item.getSubmitterId(), submitterName));
    }

    private MuseumItemVO buildVO(MuseumItemDO item, List<MuseumMediaDO> mediaList,
                                 Map<Long, String> householdMap, Map<Long, String> userMap) {
        List<MuseumMediaVO> mediaVOs = mediaList.stream()
                .map(m -> MuseumMediaVO.builder()
                        .id(m.getId())
                        .accessUrl(storageService.getAccessUrl(m.getStorageKey()))
                        .title(m.getTitle())
                        .fileType(m.getFileType())
                        .fileSize(m.getFileSize())
                        .build())
                .toList();
        return MuseumItemVO.builder()
                .id(item.getId())
                .householdId(item.getHouseholdId())
                .householdName(item.getHouseholdId() == null ? null : householdMap.get(item.getHouseholdId()))
                .type(item.getType())
                .title(item.getTitle())
                .description(item.getDescription())
                .sortYear(item.getSortYear())
                .tags(item.getTags())
                .status(item.getStatus())
                .submitterName(item.getSubmitterId() == null ? null : userMap.get(item.getSubmitterId()))
                .viewCount(item.getViewCount())
                .reviewComment(item.getReviewComment())
                .createdAt(item.getCreatedAt())
                .coverUrl(StringUtils.hasText(item.getCoverKey())
                        ? storageService.getAccessUrl(item.getCoverKey()) : null)
                .transcript(item.getTranscript())
                .media(mediaVOs)
                .build();
    }
}
