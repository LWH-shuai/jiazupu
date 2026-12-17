package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.PageResult;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.SensitiveWordChecker;
import com.family.heritage.dao.MessageDao;
import com.family.heritage.dao.UserDao;
import com.family.heritage.dto.MessageSaveDTO;
import com.family.heritage.entity.MessageDO;
import com.family.heritage.entity.UserDO;
import com.family.heritage.service.MessageService;
import com.family.heritage.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 家族留言墙服务实现
 */
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private static final int STATUS_NORMAL = 1;
    private static final int STATUS_DELETED = 2;

    private final MessageDao messageDao;
    private final UserDao userDao;

    @Override
    public PageResult<MessageVO> list(Long familyId, Long currentUserId, long pageNo, long pageSize) {
        Page<MessageDO> page = messageDao.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<MessageDO>()
                        .eq(MessageDO::getFamilyId, familyId)
                        .eq(MessageDO::getStatus, STATUS_NORMAL)
                        .orderByDesc(MessageDO::getId));
        return assemble(page, currentUserId);
    }

    @Override
    public MessageVO add(Long familyId, MessageSaveDTO dto, Long userId) {
        // 敏感词兜底过滤
        SensitiveWordChecker.check(dto.getContent());
        MessageDO message = new MessageDO();
        message.setFamilyId(familyId);
        message.setUserId(userId);
        message.setContent(dto.getContent());
        message.setStatus(STATUS_NORMAL);
        messageDao.insert(message);
        return buildVO(message, userId);
    }

    @Override
    public void delete(Long familyId, Long messageId) {
        MessageDO message = messageDao.selectById(messageId);
        if (message == null || !familyId.equals(message.getFamilyId())) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "留言不存在");
        }
        message.setStatus(STATUS_DELETED);
        messageDao.updateById(message);
    }

    private PageResult<MessageVO> assemble(Page<MessageDO> page, Long currentUserId) {
        List<Long> userIds = page.getRecords().stream().map(MessageDO::getUserId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, UserDO> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userDao.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(UserDO::getId, Function.identity()));
        List<MessageVO> list = page.getRecords().stream()
                .map(m -> buildVO(m, userMap.get(m.getUserId()), currentUserId))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private MessageVO buildVO(MessageDO message, Long currentUserId) {
        UserDO user = userDao.selectById(message.getUserId());
        return buildVO(message, user, currentUserId);
    }

    private MessageVO buildVO(MessageDO message, UserDO user, Long currentUserId) {
        return MessageVO.builder()
                .id(message.getId())
                .userId(message.getUserId())
                .nickname(user != null ? user.getNickname() : null)
                .avatarUrl(user != null ? user.getAvatarUrl() : null)
                .content(message.getContent())
                .createdAt(message.getCreatedAt())
                .mine(currentUserId != null && currentUserId.equals(message.getUserId()))
                .build();
    }
}
