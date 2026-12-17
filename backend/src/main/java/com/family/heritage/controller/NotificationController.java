package com.family.heritage.controller;

import com.family.heritage.common.PageResult;
import com.family.heritage.common.Result;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.service.NotificationService;
import com.family.heritage.vo.NotificationVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "通知")
@RestController
@RequestMapping("/v1/me/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "我的通知列表（familyId 可空 = 全部家族）")
    @GetMapping
    public Result<PageResult<NotificationVO>> list(@RequestParam(required = false) Long familyId,
                                                   @RequestParam(defaultValue = "1") long pageNo,
                                                   @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(notificationService.listMine(SecurityUtils.getUserId(), familyId, pageNo, pageSize));
    }

    @Operation(summary = "未读通知数（头部铃铛徽标；familyId 可空 = 全部家族）")
    @GetMapping("/unread-count")
    public Result<Integer> unreadCount(@RequestParam(required = false) Long familyId) {
        return Result.ok(notificationService.unreadCount(SecurityUtils.getUserId(), familyId));
    }

    @Operation(summary = "标记单条已读")
    @PutMapping("/{notificationId}/read")
    public Result<Void> markRead(@PathVariable("notificationId") Long notificationId) {
        notificationService.markRead(SecurityUtils.getUserId(), notificationId);
        return Result.ok();
    }

    @Operation(summary = "全部标记已读")
    @PutMapping("/read-all")
    public Result<Void> markAllRead() {
        notificationService.markAllRead(SecurityUtils.getUserId());
        return Result.ok();
    }
}
