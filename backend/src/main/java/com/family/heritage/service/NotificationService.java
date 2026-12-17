package com.family.heritage.service;

import com.family.heritage.common.PageResult;
import com.family.heritage.vo.NotificationVO;

/**
 * 站内通知服务（发送 + 我的通知管理）
 */
public interface NotificationService {

    void notifyUser(Long userId, Long familyId, String type, String title, String content, String targetType, Long targetId);

    /**
     * 通知家族所有管理员（新投稿待审核等）
     */
    void notifyFamilyAdmins(Long familyId, String type, String title, String content, String targetType, Long targetId);

    /**
     * 我的通知列表（familyId 可空 = 全部家族）
     */
    PageResult<NotificationVO> listMine(Long userId, Long familyId, long pageNo, long pageSize);

    /** 未读数用 int：全局 Long 会序列化为字符串（雪花 id 需要算），计数必须保持 number 供前端严格比较 */
    int unreadCount(Long userId, Long familyId);

    void markRead(Long userId, Long notificationId);

    void markAllRead(Long userId);

    /**
     * 将某目标对应的待处理通知（如 SUBMIT_PENDING）全部标记已读。
     * 审核通过/拒绝后调用：事情处理完，管理员侧红点随之消除。
     */
    void markTargetRead(String type, String targetType, Long targetId);
}
