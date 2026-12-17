package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.PageResult;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.SensitiveWordChecker;
import com.family.heritage.dao.FamilyNoticeDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.dto.NoticeSaveDTO;
import com.family.heritage.entity.FamilyNoticeDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.service.NoticeService;
import com.family.heritage.vo.NoticeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 家族公告服务实现（置顶优先，其次最新发布）
 */
@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements NoticeService {

    private final FamilyNoticeDao noticeDao;
    private final UserDao userDao;

    @Override
    public PageResult<NoticeVO> list(Long familyId, long pageNo, long pageSize) {
        Page<FamilyNoticeDO> page = noticeDao.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<FamilyNoticeDO>()
                        .eq(FamilyNoticeDO::getFamilyId, familyId)
                        .orderByDesc(FamilyNoticeDO::getIsTop)
                        .orderByDesc(FamilyNoticeDO::getId));
        return assemble(page);
    }

    @Override
    public NoticeVO create(Long familyId, NoticeSaveDTO dto, Long userId) {
        // 敏感词兜底过滤（标题/内容）
        SensitiveWordChecker.check(dto.getTitle(), dto.getContent());
        FamilyNoticeDO notice = new FamilyNoticeDO();
        notice.setFamilyId(familyId);
        notice.setTitle(dto.getTitle());
        notice.setContent(dto.getContent());
        notice.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        notice.setPublisherId(userId);
        noticeDao.insert(notice);
        return buildVO(notice, null);
    }

    @Override
    public void update(Long familyId, Long noticeId, NoticeSaveDTO dto) {
        // 敏感词兜底过滤（标题/内容）
        SensitiveWordChecker.check(dto.getTitle(), dto.getContent());
        FamilyNoticeDO notice = getNotice(familyId, noticeId);
        notice.setTitle(dto.getTitle());
        notice.setContent(dto.getContent());
        if (dto.getIsTop() != null) {
            notice.setIsTop(dto.getIsTop());
        }
        noticeDao.updateById(notice);
    }

    @Override
    public void delete(Long familyId, Long noticeId) {
        getNotice(familyId, noticeId);
        noticeDao.deleteById(noticeId);
    }

    private FamilyNoticeDO getNotice(Long familyId, Long noticeId) {
        FamilyNoticeDO notice = noticeDao.selectById(noticeId);
        if (notice == null || !familyId.equals(notice.getFamilyId())) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "公告不存在");
        }
        return notice;
    }

    private PageResult<NoticeVO> assemble(Page<FamilyNoticeDO> page) {
        List<Long> publisherIds = page.getRecords().stream().map(FamilyNoticeDO::getPublisherId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> publisherMap = publisherIds.isEmpty() ? Collections.emptyMap()
                : userDao.selectBatchIds(publisherIds).stream()
                        .collect(Collectors.toMap(UserDO::getId, UserDO::getNickname));
        List<NoticeVO> list = page.getRecords().stream()
                .map(n -> buildVO(n, n.getPublisherId() == null ? null : publisherMap.get(n.getPublisherId())))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private NoticeVO buildVO(FamilyNoticeDO notice, String publisherName) {
        return NoticeVO.builder()
                .id(notice.getId())
                .title(notice.getTitle())
                .content(notice.getContent())
                .isTop(notice.getIsTop())
                .publisherName(publisherName)
                .createdAt(notice.getCreatedAt())
                .build();
    }
}
