package com.family.heritage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.family.heritage.exception.BizException;
import com.family.heritage.common.PageResult;
import com.family.heritage.common.ResultCode;
import com.family.heritage.dao.FamilyMemberDao;
import com.family.heritage.dao.NotificationDao;
import com.family.heritage.entity.FamilyMemberDO;
import com.family.heritage.entity.NotificationDO;
import com.family.heritage.service.NotificationService;
import com.family.heritage.vo.NotificationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 站内通知服务实现
 */
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationDao notificationDao;
    private final FamilyMemberDao familyMemberDao;

    @Override
    public void notifyUser(Long userId, Long familyId, String type, String title, String content,
                           String targetType, Long targetId) {
        NotificationDO notification = new NotificationDO();
        notification.setUserId(userId);
        notification.setFamilyId(familyId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setTargetType(targetType);
        notification.setTargetId(targetId);
        notification.setIsRead(0);
        notificationDao.insert(notification);
    }

    @Override
    public void notifyFamilyAdmins(Long familyId, String type, String title, String content,
                                   String targetType, Long targetId) {
        List<FamilyMemberDO> admins = familyMemberDao.selectList(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, 1)
                .in(FamilyMemberDO::getRole, "family_admin", "household_admin"));
        for (FamilyMemberDO admin : admins) {
            notifyUser(admin.getUserId(), familyId, type, title, content, targetType, targetId);
        }
    }

    @Override
    public PageResult<NotificationVO> listMine(Long userId, Long familyId, long pageNo, long pageSize) {
        Page<NotificationDO> page = notificationDao.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<NotificationDO>()
                        .eq(NotificationDO::getUserId, userId)
                        .eq(familyId != null, NotificationDO::getFamilyId, familyId)
                        .orderByDesc(NotificationDO::getId));
        List<NotificationVO> list = page.getRecords().stream()
                .map(this::buildVO)
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public int unreadCount(Long userId, Long familyId) {
        return notificationDao.selectCount(new LambdaQueryWrapper<NotificationDO>()
                .eq(NotificationDO::getUserId, userId)
                .eq(familyId != null, NotificationDO::getFamilyId, familyId)
                .eq(NotificationDO::getIsRead, 0)).intValue();
    }

    @Override
    public void markRead(Long userId, Long notificationId) {
        NotificationDO notification = notificationDao.selectById(notificationId);
        if (notification == null || !userId.equals(notification.getUserId())) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND, "通知不存在");
        }
        notification.setIsRead(1);
        notificationDao.updateById(notification);
    }

    @Override
    public void markAllRead(Long userId) {
        notificationDao.update(null, Wrappers.lambdaUpdate(NotificationDO.class)
                .eq(NotificationDO::getUserId, userId)
                .eq(NotificationDO::getIsRead, 0)
                .set(NotificationDO::getIsRead, 1));
    }

    @Override
    public void markTargetRead(String type, String targetType, Long targetId) {
        notificationDao.update(null, Wrappers.lambdaUpdate(NotificationDO.class)
                .eq(NotificationDO::getType, type)
                .eq(NotificationDO::getTargetType, targetType)
                .eq(NotificationDO::getTargetId, targetId)
                .eq(NotificationDO::getIsRead, 0)
                .set(NotificationDO::getIsRead, 1));
    }

    private NotificationVO buildVO(NotificationDO notification) {
        return NotificationVO.builder()
                .id(notification.getId())
                .familyId(notification.getFamilyId())
                .type(notification.getType())
                .title(notification.getTitle())
                .content(notification.getContent())
                .targetType(notification.getTargetType())
                .targetId(notification.getTargetId())
                .isRead(notification.getIsRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
