package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.PageResult;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.RoleType;
import com.family.heritage.dao.CommentDao;
import com.family.heritage.dao.ContentLikeDao;
import com.family.heritage.dao.FamilyDao;
import com.family.heritage.dao.FamilyGenerationCharDao;
import com.family.heritage.dao.FamilyHistoryDao;
import com.family.heritage.dao.FamilyJoinRequestDao;
import com.family.heritage.dao.FamilyMemberDao;
import com.family.heritage.dao.FamilyNoticeDao;
import com.family.heritage.dao.HouseholdDao;
import com.family.heritage.dao.MarriageDao;
import com.family.heritage.dao.MessageDao;
import com.family.heritage.dao.MuseumItemDao;
import com.family.heritage.dao.MuseumMediaDao;
import com.family.heritage.dao.NotificationDao;
import com.family.heritage.dao.PersonDao;
import com.family.heritage.dao.TimelineEventDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.dao.ContentEditProposalDao;
import com.family.heritage.dto.BindPersonDTO;
import com.family.heritage.dto.CreateFamilyDTO;
import com.family.heritage.dto.JoinApplyDTO;
import com.family.heritage.dto.UpdateFamilyDTO;
import com.family.heritage.entity.CommentDO;
import com.family.heritage.entity.ContentEditProposalDO;
import com.family.heritage.entity.ContentLikeDO;
import com.family.heritage.entity.FamilyDO;
import com.family.heritage.entity.FamilyGenerationCharDO;
import com.family.heritage.entity.FamilyHistoryDO;
import com.family.heritage.entity.FamilyJoinRequestDO;
import com.family.heritage.entity.FamilyMemberDO;
import com.family.heritage.entity.FamilyNoticeDO;
import com.family.heritage.entity.HouseholdDO;
import com.family.heritage.entity.MarriageDO;
import com.family.heritage.entity.MessageDO;
import com.family.heritage.entity.MuseumItemDO;
import com.family.heritage.entity.MuseumMediaDO;
import com.family.heritage.entity.NotificationDO;
import com.family.heritage.entity.PersonDO;
import com.family.heritage.entity.TimelineEventDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.service.FamilyService;
import com.family.heritage.service.NotificationService;
import com.family.heritage.service.StorageService;
import com.family.heritage.vo.FamilyInviteVO;
import com.family.heritage.vo.MyBindingVO;
import com.family.heritage.vo.FamilyMemberVO;
import com.family.heritage.vo.FamilySimpleVO;
import com.family.heritage.vo.FamilyVO;
import com.family.heritage.vo.HouseholdVO;
import com.family.heritage.vo.JoinRequestVO;
import com.family.heritage.vo.MyRoleVO;
import com.family.heritage.vo.PendingCountVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 家族服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FamilyServiceImpl implements FamilyService {

    private static final String INVITE_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int INVITE_CODE_LENGTH = 8;
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    /** 审核动作（与状态值区分：动作 APPROVE/REJECT，状态 APPROVED/REJECTED） */
    private static final String ACTION_APPROVE = "APPROVE";
    private static final int MEMBER_STATUS_ACTIVE = 1;
    private static final int MEMBER_STATUS_REMOVED = 0;

    /** 封面允许的图片扩展名 */
    private static final Set<String> COVER_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private final FamilyDao familyDao;
    private final FamilyMemberDao familyMemberDao;
    private final FamilyJoinRequestDao joinRequestDao;
    private final HouseholdDao householdDao;
    private final PersonDao personDao;
    private final UserDao userDao;
    private final NotificationService notificationService;
    private final StorageService storageService;
    private final MarriageDao marriageDao;
    private final MuseumItemDao museumItemDao;
    private final MuseumMediaDao museumMediaDao;
    private final TimelineEventDao timelineEventDao;
    private final FamilyHistoryDao familyHistoryDao;
    private final FamilyNoticeDao familyNoticeDao;
    private final MessageDao messageDao;
    private final ContentEditProposalDao contentEditProposalDao;
    private final CommentDao commentDao;
    private final ContentLikeDao contentLikeDao;
    private final NotificationDao notificationDao;
    private final FamilyGenerationCharDao familyGenerationCharDao;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FamilyVO create(CreateFamilyDTO dto, Long userId) {
        FamilyDO family = new FamilyDO();
        family.setName(dto.getName());
        family.setSurname(dto.getSurname());
        family.setOriginPlace(dto.getOriginPlace());
        family.setIntro(dto.getIntro());
        family.setCoverUrl(dto.getCoverUrl());
        family.setCreatorId(userId);
        family.setInviteCode(generateUniqueInviteCode());
        family.setMemberCount(1);
        family.setStatus(1);
        familyDao.insert(family);

        // 创建者 = 首任家族管理员
        FamilyMemberDO member = new FamilyMemberDO();
        member.setUserId(userId);
        member.setFamilyId(family.getId());
        member.setRole(RoleType.FAMILY_ADMIN.getCode());
        member.setJoinType(1);
        member.setStatus(MEMBER_STATUS_ACTIVE);
        familyMemberDao.insert(member);
        //测试
        log.info("ceshi");
        log.info("家族创建成功: familyId={}, name={}, creatorId={}", family.getId(), family.getName(), userId);
        return buildFamilyVO(family, RoleType.FAMILY_ADMIN);
    }

    @Override
    public FamilyVO getDetail(Long familyId, Long userId) {
        FamilyDO family = getFamily(familyId);
        FamilyMemberDO member = getActiveMember(userId, familyId);
        RoleType role = RoleType.fromCode(member.getRole());
        FamilyVO.FamilyVOBuilder builder = FamilyVO.builder()
                .id(family.getId())
                .name(family.getName())
                .surname(family.getSurname())
                .originPlace(family.getOriginPlace())
                .intro(family.getIntro())
                .generationChars(loadGenerationChars(familyId))
                .generationBase(family.getGenerationBase())
                .coverUrl(resolveCoverUrl(family))
                .memberCount(family.getMemberCount())
                .personCount(countPersons(familyId))
                .householdCount(Math.toIntExact(householdDao.selectCount(
                        new LambdaQueryWrapper<HouseholdDO>().eq(HouseholdDO::getFamilyId, familyId))))
                .createdAt(family.getCreatedAt())
                .myRole(role.getCode());
        // 邀请码仅家族管理员可见
        if (role == RoleType.FAMILY_ADMIN) {
            builder.inviteCode(family.getInviteCode());
        }
        return builder.build();
    }

    @Override
    public void update(Long familyId, UpdateFamilyDTO dto) {
        FamilyDO family = getFamily(familyId);
        family.setName(dto.getName());
        family.setSurname(dto.getSurname());
        family.setOriginPlace(dto.getOriginPlace());
        family.setIntro(dto.getIntro());
        family.setCoverUrl(dto.getCoverUrl());
        familyDao.updateById(family);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGenerationChars(Long familyId, String generationChars, Integer generationBase) {
        // 替换式写入：先清空本家族配置，再按顺序插入（独立表存储，family_id 关联）
        familyGenerationCharDao.delete(new LambdaQueryWrapper<FamilyGenerationCharDO>()
                .eq(FamilyGenerationCharDO::getFamilyId, familyId));
        List<String> chars = normalizeGenerationChars(generationChars);
        for (int i = 0; i < chars.size(); i++) {
            FamilyGenerationCharDO row = new FamilyGenerationCharDO();
            row.setFamilyId(familyId);
            row.setCharValue(chars.get(i));
            row.setSortNo(i);
            familyGenerationCharDao.insert(row);
        }
        // 基准世代（列表第 1 条对应的世数）
        FamilyDO family = getFamily(familyId);
        family.setGenerationBase(generationBase);
        familyDao.updateById(family);
    }

    /** 辈分字归一化：按中英文逗号/顿号/分号/换行/空格切分，去空去重；空返回空列表（清空配置） */
    private List<String> normalizeGenerationChars(String raw) {
        if (!StringUtils.hasText(raw)) {
            return Collections.emptyList();
        }
        return Arrays.stream(raw.split("[，,、;；\\n\\r\\s]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }

    /** 读取家族辈分字配置，逗号拼接输出（无配置返回 null） */
    private String loadGenerationChars(Long familyId) {
        List<FamilyGenerationCharDO> rows = familyGenerationCharDao.selectList(
                new LambdaQueryWrapper<FamilyGenerationCharDO>()
                        .eq(FamilyGenerationCharDO::getFamilyId, familyId)
                        .orderByAsc(FamilyGenerationCharDO::getSortNo));
        if (rows.isEmpty()) {
            return null;
        }
        return rows.stream().map(FamilyGenerationCharDO::getCharValue).collect(Collectors.joining(","));
    }

    @Override
    public String updateCover(Long familyId, MultipartFile file) {
        // 封面仅允许图片
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dotIndex = originalName.lastIndexOf('.');
        String ext = dotIndex >= 0 ? originalName.substring(dotIndex + 1).toLowerCase(Locale.ROOT) : "";
        if (!COVER_EXTENSIONS.contains(ext)) {
            throw new BizException(ResultCode.FILE_TYPE_NOT_ALLOWED);
        }
        FamilyDO family = getFamily(familyId);
        String key = storageService.upload(file, "family_cover", familyId, "image");
        family.setCoverKey(key);
        familyDao.updateById(family);
        return storageService.getAccessUrl(key);
    }

    @Override
    public String resetInviteCode(Long familyId) {
        FamilyDO family = getFamily(familyId);
        String newCode = generateUniqueInviteCode();
        family.setInviteCode(newCode);
        familyDao.updateById(family);
        return newCode;
    }

    @Override
    public List<FamilySimpleVO> listMine(Long userId) {
        List<FamilyMemberDO> members = familyMemberDao.selectList(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, userId)
                .eq(FamilyMemberDO::getStatus, MEMBER_STATUS_ACTIVE));
        if (members.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> familyIds = members.stream().map(FamilyMemberDO::getFamilyId).toList();
        Map<Long, FamilyDO> familyMap = familyDao.selectBatchIds(familyIds).stream()
                .collect(Collectors.toMap(FamilyDO::getId, Function.identity()));
        List<Long> householdIds = members.stream().map(FamilyMemberDO::getHouseholdId).filter(Objects::nonNull).toList();
        Map<Long, String> householdNameMap = householdIds.isEmpty() ? Collections.emptyMap()
                : householdDao.selectBatchIds(householdIds).stream()
                        .collect(Collectors.toMap(HouseholdDO::getId, HouseholdDO::getName));
        Map<Long, Long> householdCountMap = householdDao.selectList(
                        new LambdaQueryWrapper<HouseholdDO>().in(HouseholdDO::getFamilyId, familyIds)).stream()
                .collect(Collectors.groupingBy(HouseholdDO::getFamilyId, Collectors.counting()));
        Map<Long, Long> personCountMap = personDao.selectList(
                        new LambdaQueryWrapper<PersonDO>()
                                .select(PersonDO::getFamilyId)
                                .in(PersonDO::getFamilyId, familyIds)).stream()
                .collect(Collectors.groupingBy(PersonDO::getFamilyId, Collectors.counting()));

        return members.stream()
                .filter(m -> familyMap.containsKey(m.getFamilyId()))
                .map(m -> {
                    FamilyDO f = familyMap.get(m.getFamilyId());
                    return FamilySimpleVO.builder()
                            .id(f.getId())
                            .name(f.getName())
                            .surname(f.getSurname())
                            .coverUrl(resolveCoverUrl(f))
                            .memberCount(f.getMemberCount())
                            .personCount(personCountMap.getOrDefault(f.getId(), 0L).intValue())
                            .householdCount(householdCountMap.getOrDefault(f.getId(), 0L).intValue())
                            .myRole(m.getRole())
                            .householdName(m.getHouseholdId() == null ? null : householdNameMap.get(m.getHouseholdId()))
                            .intro(f.getIntro())
                            .build();
                })
                .toList();
    }

    @Override
    public MyRoleVO getMyRole(Long familyId, Long userId) {
        FamilyMemberDO member = getActiveMember(userId, familyId);
        String householdName = null;
        if (member.getHouseholdId() != null) {
            HouseholdDO household = householdDao.selectById(member.getHouseholdId());
            householdName = household != null ? household.getName() : null;
        }
        return MyRoleVO.builder()
                .role(member.getRole())
                .householdId(member.getHouseholdId())
                .householdName(householdName)
                .build();
    }

    @Override
    public PageResult<FamilyMemberVO> getMembers(Long familyId, long pageNo, long pageSize) {
        Page<FamilyMemberDO> page = familyMemberDao.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<FamilyMemberDO>()
                        .eq(FamilyMemberDO::getFamilyId, familyId)
                        .eq(FamilyMemberDO::getStatus, MEMBER_STATUS_ACTIVE)
                        .orderByAsc(FamilyMemberDO::getId));
        List<FamilyMemberVO> list = page.getRecords().stream()
                .map(m -> assembleMemberVO(m, familyId))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public FamilyInviteVO getByInviteCode(String inviteCode) {
        FamilyDO family = familyDao.selectOne(new LambdaQueryWrapper<FamilyDO>()
                .eq(FamilyDO::getInviteCode, inviteCode.trim().toUpperCase()));
        if (family == null) {
            throw new BizException(ResultCode.INVITE_CODE_INVALID);
        }
        List<HouseholdVO> households = householdDao.selectList(new LambdaQueryWrapper<HouseholdDO>()
                        .eq(HouseholdDO::getFamilyId, family.getId())
                        .orderByAsc(HouseholdDO::getSortOrder))
                .stream()
                .map(h -> HouseholdVO.builder()
                        .id(h.getId())
                        .familyId(h.getFamilyId())
                        .name(h.getName())
                        .ancestorId(h.getAncestorId())
                        .intro(h.getIntro())
                        .sortOrder(h.getSortOrder())
                        .build())
                .toList();
        return FamilyInviteVO.builder()
                .familyId(family.getId())
                .familyName(family.getName())
                .surname(family.getSurname())
                .intro(family.getIntro())
                .households(households)
                .build();
    }

    @Override
    public void applyJoin(Long familyId, JoinApplyDTO dto, Long userId) {
        FamilyDO family = getFamily(familyId);
        if (!family.getInviteCode().equalsIgnoreCase(dto.getInviteCode())) {
            throw new BizException(ResultCode.INVITE_CODE_INVALID);
        }
        Long existsMember = familyMemberDao.selectCount(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, userId)
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, MEMBER_STATUS_ACTIVE));
        if (existsMember > 0) {
            throw new BizException(ResultCode.ALREADY_MEMBER);
        }
        Long pendingCount = joinRequestDao.selectCount(new LambdaQueryWrapper<FamilyJoinRequestDO>()
                .eq(FamilyJoinRequestDO::getUserId, userId)
                .eq(FamilyJoinRequestDO::getFamilyId, familyId)
                .eq(FamilyJoinRequestDO::getStatus, STATUS_PENDING));
        if (pendingCount > 0) {
            throw new BizException(ResultCode.JOIN_REQUEST_EXISTS);
        }
        validateHousehold(familyId, dto.getHouseholdId());
        validateBindPerson(familyId, dto.getPersonId());

        FamilyJoinRequestDO request = new FamilyJoinRequestDO();
        request.setUserId(userId);
        request.setFamilyId(familyId);
        request.setHouseholdId(dto.getHouseholdId());
        request.setPersonId(dto.getPersonId());
        request.setGeneration(dto.getGeneration());
        request.setRealName(dto.getRealName());
        request.setReason(dto.getReason());
        request.setStatus(STATUS_PENDING);
        joinRequestDao.insert(request);
    }

    @Override
    public PageResult<JoinRequestVO> listJoinRequests(Long familyId, String status, long pageNo, long pageSize) {
        Page<FamilyJoinRequestDO> page = joinRequestDao.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<FamilyJoinRequestDO>()
                        .eq(FamilyJoinRequestDO::getFamilyId, familyId)
                        .eq(StringUtils.hasText(status), FamilyJoinRequestDO::getStatus, status)
                        .orderByDesc(FamilyJoinRequestDO::getId));
        return assembleJoinRequests(page);
    }

    @Override
    public PageResult<JoinRequestVO> listMyJoinRequests(Long userId, long pageNo, long pageSize) {
        Page<FamilyJoinRequestDO> page = joinRequestDao.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<FamilyJoinRequestDO>()
                        .eq(FamilyJoinRequestDO::getUserId, userId)
                        .orderByDesc(FamilyJoinRequestDO::getId));
        return assembleJoinRequests(page);
    }

    private PageResult<JoinRequestVO> assembleJoinRequests(Page<FamilyJoinRequestDO> page) {
        List<Long> userIds = page.getRecords().stream().map(FamilyJoinRequestDO::getUserId).distinct().toList();
        Map<Long, UserDO> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userDao.selectBatchIds(userIds).stream().collect(Collectors.toMap(UserDO::getId, Function.identity()));
        List<Long> familyIds = page.getRecords().stream().map(FamilyJoinRequestDO::getFamilyId).distinct().toList();
        Map<Long, String> familyNameMap = familyIds.isEmpty() ? Collections.emptyMap()
                : familyDao.selectBatchIds(familyIds).stream()
                        .collect(Collectors.toMap(FamilyDO::getId, FamilyDO::getName));
        List<Long> householdIds = page.getRecords().stream().map(FamilyJoinRequestDO::getHouseholdId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> householdMap = householdIds.isEmpty() ? Collections.emptyMap()
                : householdDao.selectBatchIds(householdIds).stream()
                        .collect(Collectors.toMap(HouseholdDO::getId, HouseholdDO::getName));
        List<Long> personIds = page.getRecords().stream().map(FamilyJoinRequestDO::getPersonId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> personMap = personIds.isEmpty() ? Collections.emptyMap()
                : personDao.selectBatchIds(personIds).stream()
                        .collect(Collectors.toMap(PersonDO::getId, PersonDO::getName));

        List<JoinRequestVO> list = page.getRecords().stream().map(r -> {
            UserDO user = userMap.get(r.getUserId());
            return JoinRequestVO.builder()
                    .id(r.getId())
                    .familyId(r.getFamilyId())
                    .familyName(familyNameMap.get(r.getFamilyId()))
                    .userId(r.getUserId())
                    .nickname(user != null ? user.getNickname() : null)
                    .avatarUrl(user != null ? user.getAvatarUrl() : null)
                    .phone(maskPhone(user != null ? user.getPhone() : null))
                    .householdId(r.getHouseholdId())
                    .householdName(r.getHouseholdId() == null ? null : householdMap.get(r.getHouseholdId()))
                    .personId(r.getPersonId())
                    .personName(r.getPersonId() == null ? null : personMap.get(r.getPersonId()))
                    .generation(r.getGeneration())
                    .realName(r.getRealName())
                    .reason(r.getReason())
                    .status(r.getStatus())
                    .reviewComment(r.getReviewComment())
                    .createdAt(r.getCreatedAt())
                    .build();
        }).toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewJoin(Long familyId, Long requestId, String action, String comment, Long reviewerId) {
        FamilyJoinRequestDO request = joinRequestDao.selectById(requestId);
        if (request == null || !familyId.equals(request.getFamilyId())) {
            throw new BizException(ResultCode.JOIN_REQUEST_NOT_FOUND);
        }
        if (!STATUS_PENDING.equals(request.getStatus())) {
            throw new BizException(ResultCode.ALREADY_REVIEWED);
        }
        if (ACTION_APPROVE.equals(action)) {
            // 并发防护：再次校验未加入
            Long existsMember = familyMemberDao.selectCount(new LambdaQueryWrapper<FamilyMemberDO>()
                    .eq(FamilyMemberDO::getUserId, request.getUserId())
                    .eq(FamilyMemberDO::getFamilyId, familyId)
                    .eq(FamilyMemberDO::getStatus, MEMBER_STATUS_ACTIVE));
            if (existsMember > 0) {
                throw new BizException(ResultCode.ALREADY_MEMBER);
            }
            validateBindPerson(familyId, request.getPersonId());
            // 入族申请通过 → 同一事务插入成员关系（最易错的一致性问题）
            FamilyMemberDO member = new FamilyMemberDO();
            member.setUserId(request.getUserId());
            member.setFamilyId(familyId);
            member.setHouseholdId(request.getHouseholdId());
            member.setRole(RoleType.MEMBER.getCode());
            member.setJoinType(2);
            member.setPersonId(request.getPersonId());
            member.setGeneration(request.getGeneration());
            member.setStatus(MEMBER_STATUS_ACTIVE);
            familyMemberDao.insert(member);
            incrementMemberCount(familyId, 1);
            request.setStatus(STATUS_APPROVED);
            notificationService.notifyUser(request.getUserId(), familyId, "JOIN_APPROVED", "入族申请已通过",
                    "你的入族申请已通过审核，欢迎加入家族！", "family", familyId);
        } else {
            request.setStatus(STATUS_REJECTED);
            // 拒绝意见落库 review_comment 列（通过时忽略该参数）
            request.setReviewComment(comment);
            notificationService.notifyUser(request.getUserId(), familyId, "JOIN_REJECTED", "入族申请未通过",
                    StringUtils.hasText(comment) ? "审核意见：" + comment : "很遗憾，你的入族申请未通过审核。",
                    "family", familyId);
        }
        request.setReviewerId(reviewerId);
        request.setReviewedAt(LocalDateTime.now());
        joinRequestDao.updateById(request);
    }

    @Override
    public void bindPerson(Long familyId, BindPersonDTO dto, Long userId) {
        FamilyMemberDO member = getActiveMember(userId, familyId);
        validateBindPerson(familyId, dto.getPersonId(), userId);
        member.setPersonId(dto.getPersonId());
        member.setGeneration(dto.getGeneration());
        familyMemberDao.updateById(member);
    }

    @Override
    public MyBindingVO getMyBinding(Long familyId, Long userId) {
        FamilyMemberDO member = getActiveMember(userId, familyId);
        if (member.getPersonId() == null) {
            return null;
        }
        PersonDO person = personDao.selectById(member.getPersonId());
        if (person == null) {
            return null;
        }
        return MyBindingVO.builder()
                .personId(person.getId())
                .personName(person.getName())
                .generation(person.getGeneration())
                .gender(person.getGender())
                .build();
    }

    @Override
    public void unbindPerson(Long familyId, Long userId) {
        FamilyMemberDO member = getActiveMember(userId, familyId);
        if (member.getPersonId() == null) {
            return;
        }
        // updateById 默认忽略 null 字段，需用 UpdateWrapper 显式置空
        familyMemberDao.update(null, Wrappers.lambdaUpdate(FamilyMemberDO.class)
                .eq(FamilyMemberDO::getId, member.getId())
                .set(FamilyMemberDO::getPersonId, null)
                .set(FamilyMemberDO::getGeneration, null));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long familyId, Long targetUserId) {
        FamilyMemberDO target = familyMemberDao.selectOne(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, targetUserId)
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, MEMBER_STATUS_ACTIVE));
        if (target == null) {
            throw new BizException(ResultCode.MEMBER_NOT_FOUND);
        }
        if (RoleType.FAMILY_ADMIN.getCode().equals(target.getRole())) {
            throw new BizException(ResultCode.CANNOT_REMOVE_ADMIN);
        }
        target.setStatus(MEMBER_STATUS_REMOVED);
        familyMemberDao.updateById(target);
        incrementMemberCount(familyId, -1);
        notificationService.notifyUser(targetUserId, familyId, "SYSTEM", "已被移出家族",
                "你已被家族管理员移出该家族。", "family", familyId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferAdmin(Long familyId, Long operatorId, Long targetUserId) {
        FamilyDO family = getFamily(familyId);
        if (operatorId.equals(targetUserId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "不能转让给自己");
        }
        FamilyMemberDO target = familyMemberDao.selectOne(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, targetUserId)
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, MEMBER_STATUS_ACTIVE));
        if (target == null) {
            throw new BizException(ResultCode.MEMBER_NOT_FOUND, "目标成员不存在或已不在该家族");
        }
        // 原管理员降为普通成员（家族管理员 householdId 约定为 NULL=全家族）
        FamilyMemberDO operator = getActiveMember(operatorId, familyId);
        operator.setRole(RoleType.MEMBER.getCode());
        operator.setHouseholdId(null);
        familyMemberDao.updateById(operator);
        // 目标升为家族管理员
        target.setRole(RoleType.FAMILY_ADMIN.getCode());
        target.setHouseholdId(null);
        familyMemberDao.updateById(target);
        // creator_id 语义保持「现任家族管理员」，供注销账号等流程校验
        family.setCreatorId(targetUserId);
        familyDao.updateById(family);
        notificationService.notifyUser(targetUserId, familyId, "SYSTEM", "你已成为家族管理员",
                "「" + family.getName() + "」的管理权已转让给你，请妥善保管邀请码并履行审核职责。",
                "family", familyId);
        log.info("家族管理员已转让: familyId={}, from={} to={}", familyId, operatorId, targetUserId);
    }

    // ---------------- 私有辅助 ----------------

    private FamilyDO getFamily(Long familyId) {
        FamilyDO family = familyDao.selectById(familyId);
        if (family == null) {
            throw new BizException(ResultCode.FAMILY_NOT_FOUND);
        }
        return family;
    }

    private FamilyMemberDO getActiveMember(Long userId, Long familyId) {
        FamilyMemberDO member = familyMemberDao.selectOne(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, userId)
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, MEMBER_STATUS_ACTIVE));
        if (member == null) {
            throw new BizException(ResultCode.NOT_FAMILY_MEMBER);
        }
        return member;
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

    private void validateBindPerson(Long familyId, Long personId) {
        validateBindPerson(familyId, personId, null);
    }

    /**
     * 校验谱系人物属于本家族且未被其他账号绑定
     */
    private void validateBindPerson(Long familyId, Long personId, Long excludeUserId) {
        if (personId == null) {
            return;
        }
        PersonDO person = personDao.selectById(personId);
        if (person == null || !familyId.equals(person.getFamilyId())) {
            throw new BizException(ResultCode.PERSON_NOT_FOUND);
        }
        LambdaQueryWrapper<FamilyMemberDO> wrapper = new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getPersonId, personId)
                .eq(FamilyMemberDO::getStatus, MEMBER_STATUS_ACTIVE);
        if (excludeUserId != null) {
            wrapper.ne(FamilyMemberDO::getUserId, excludeUserId);
        }
        if (familyMemberDao.selectCount(wrapper) > 0) {
            throw new BizException(ResultCode.PERSON_ALREADY_BOUND);
        }
    }

    private void incrementMemberCount(Long familyId, int delta) {
        familyDao.update(null, Wrappers.lambdaUpdate(FamilyDO.class)
                .eq(FamilyDO::getId, familyId)
                .setSql("member_count = GREATEST(member_count + " + delta + ", 0)"));
    }

    private FamilyVO buildFamilyVO(FamilyDO family, RoleType role) {
        return FamilyVO.builder()
                .id(family.getId())
                .name(family.getName())
                .surname(family.getSurname())
                .originPlace(family.getOriginPlace())
                .intro(family.getIntro())
                .generationChars(loadGenerationChars(family.getId()))
                .generationBase(family.getGenerationBase())
                .coverUrl(resolveCoverUrl(family))
                .memberCount(family.getMemberCount())
                .personCount(countPersons(family.getId()))
                .householdCount(Math.toIntExact(householdDao.selectCount(
                        new LambdaQueryWrapper<HouseholdDO>().eq(HouseholdDO::getFamilyId, family.getId()))))
                .createdAt(family.getCreatedAt())
                .myRole(role.getCode())
                .inviteCode(role == RoleType.FAMILY_ADMIN ? family.getInviteCode() : null)
                .build();
    }

    /** 族人数量：族谱人物数（逻辑删除自动过滤） */
    private Integer countPersons(Long familyId) {
        return Math.toIntExact(personDao.selectCount(
                new LambdaQueryWrapper<PersonDO>().eq(PersonDO::getFamilyId, familyId)));
    }

    /** 封面访问地址：coverKey 优先（签名 URL），兼容旧 coverUrl 数据 */
    private String resolveCoverUrl(FamilyDO family) {
        if (StringUtils.hasText(family.getCoverKey())) {
            return storageService.getAccessUrl(family.getCoverKey());
        }
        return family.getCoverUrl();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dissolve(Long familyId) {
        FamilyDO family = getFamily(familyId);
        // 家族树：人物、婚姻
        personDao.delete(new LambdaQueryWrapper<PersonDO>().eq(PersonDO::getFamilyId, familyId));
        marriageDao.delete(new LambdaQueryWrapper<MarriageDO>().eq(MarriageDO::getFamilyId, familyId));
        // 分支
        householdDao.delete(new LambdaQueryWrapper<HouseholdDO>().eq(HouseholdDO::getFamilyId, familyId));
        // 博物馆：媒体随藏品删除
        List<MuseumItemDO> museumItems = museumItemDao.selectList(
                new LambdaQueryWrapper<MuseumItemDO>().eq(MuseumItemDO::getFamilyId, familyId));
        if (!museumItems.isEmpty()) {
            List<Long> itemIds = museumItems.stream().map(MuseumItemDO::getId).toList();
            museumMediaDao.delete(new LambdaQueryWrapper<MuseumMediaDO>()
                    .in(MuseumMediaDO::getItemId, itemIds));
        }
        museumItemDao.delete(new LambdaQueryWrapper<MuseumItemDO>().eq(MuseumItemDO::getFamilyId, familyId));
        // 时间轴、家族史、公告、留言、提案、入族申请
        timelineEventDao.delete(new LambdaQueryWrapper<TimelineEventDO>().eq(TimelineEventDO::getFamilyId, familyId));
        familyHistoryDao.delete(new LambdaQueryWrapper<FamilyHistoryDO>().eq(FamilyHistoryDO::getFamilyId, familyId));
        familyNoticeDao.delete(new LambdaQueryWrapper<FamilyNoticeDO>().eq(FamilyNoticeDO::getFamilyId, familyId));
        messageDao.delete(new LambdaQueryWrapper<MessageDO>().eq(MessageDO::getFamilyId, familyId));
        contentEditProposalDao.delete(new LambdaQueryWrapper<ContentEditProposalDO>()
                .eq(ContentEditProposalDO::getFamilyId, familyId));
        joinRequestDao.delete(new LambdaQueryWrapper<FamilyJoinRequestDO>()
                .eq(FamilyJoinRequestDO::getFamilyId, familyId));
        // 评论、点赞、站内通知（family_id 冗余列，随家族一并清理避免残留）
        commentDao.delete(new LambdaQueryWrapper<CommentDO>().eq(CommentDO::getFamilyId, familyId));
        contentLikeDao.delete(new LambdaQueryWrapper<ContentLikeDO>().eq(ContentLikeDO::getFamilyId, familyId));
        notificationDao.delete(new LambdaQueryWrapper<NotificationDO>().eq(NotificationDO::getFamilyId, familyId));
        // 辈分字配置
        familyGenerationCharDao.delete(new LambdaQueryWrapper<FamilyGenerationCharDO>()
                .eq(FamilyGenerationCharDO::getFamilyId, familyId));
        // 用户与家族的绑定关系（不删用户表）
        familyMemberDao.delete(new LambdaQueryWrapper<FamilyMemberDO>().eq(FamilyMemberDO::getFamilyId, familyId));
        // 家族本体
        familyDao.deleteById(familyId);
        // COS 中该家族全部文件（失败仅告警，残留 key 已不可达）
        try {
            storageService.deleteByPrefix(StorageService.FAMILY_ROOT_DIR + "/" + familyId + "/");
        } catch (Exception e) {
            log.warn("解散家族清理存储失败: familyId={}, name={}", familyId, family.getName(), e);
        }
        log.info("家族已解散: familyId={}, name={}", familyId, family.getName());
    }

    @Override
    public PendingCountVO pendingCount(Long familyId) {
        getFamily(familyId);
        // 四类待审内容均以 status='PENDING' 计数（join_request 另有 CANCELLED，不计入）
        long joinRequests = joinRequestDao.selectCount(new LambdaQueryWrapper<FamilyJoinRequestDO>()
                .eq(FamilyJoinRequestDO::getFamilyId, familyId)
                .eq(FamilyJoinRequestDO::getStatus, STATUS_PENDING));
        long timelineEvents = timelineEventDao.selectCount(new LambdaQueryWrapper<TimelineEventDO>()
                .eq(TimelineEventDO::getFamilyId, familyId)
                .eq(TimelineEventDO::getStatus, STATUS_PENDING));
        long museumItems = museumItemDao.selectCount(new LambdaQueryWrapper<MuseumItemDO>()
                .eq(MuseumItemDO::getFamilyId, familyId)
                .eq(MuseumItemDO::getStatus, STATUS_PENDING));
        long proposals = contentEditProposalDao.selectCount(new LambdaQueryWrapper<ContentEditProposalDO>()
                .eq(ContentEditProposalDO::getFamilyId, familyId)
                .eq(ContentEditProposalDO::getStatus, STATUS_PENDING));
        return PendingCountVO.builder()
                .joinRequests((int) joinRequests)
                .timelineEvents((int) timelineEvents)
                .museumItems((int) museumItems)
                .proposals((int) proposals)
                .build();
    }

    private FamilyMemberVO assembleMemberVO(FamilyMemberDO member, Long familyId) {
        UserDO user = userDao.selectById(member.getUserId());
        String householdName = null;
        if (member.getHouseholdId() != null) {
            HouseholdDO household = householdDao.selectById(member.getHouseholdId());
            householdName = household != null ? household.getName() : null;
        }
        String personName = null;
        if (member.getPersonId() != null) {
            PersonDO person = personDao.selectById(member.getPersonId());
            personName = person != null ? person.getName() : null;
        }
        return FamilyMemberVO.builder()
                .userId(member.getUserId())
                .nickname(user != null ? user.getNickname() : null)
                .avatarUrl(user != null ? user.getAvatarUrl() : null)
                .phone(user != null ? user.getPhone() : null)
                .role(member.getRole())
                .householdId(member.getHouseholdId())
                .householdName(householdName)
                .personId(member.getPersonId())
                .personName(personName)
                .generation(member.getGeneration())
                .joinType(member.getJoinType())
                .joinedAt(member.getCreatedAt())
                .build();
    }

    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone) || phone.length() != 11) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    /**
     * 生成唯一邀请码（8 位，去除易混淆字符 0/O/1/I）
     */
    private String generateUniqueInviteCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder(INVITE_CODE_LENGTH);
            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (int i = 0; i < INVITE_CODE_LENGTH; i++) {
                sb.append(INVITE_CODE_CHARS.charAt(random.nextInt(INVITE_CODE_CHARS.length())));
            }
            String code = sb.toString();
            Long count = familyDao.selectCount(new LambdaQueryWrapper<FamilyDO>().eq(FamilyDO::getInviteCode, code));
            if (count == 0) {
                return code;
            }
        }
        throw new BizException(ResultCode.SERVER_ERROR, "邀请码生成失败，请重试");
    }
}
