package com.family.heritage.controller;

import com.family.heritage.common.PageResult;
import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.ReviewDTO;
import com.family.heritage.dto.TimelineEventSaveDTO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.TimelineService;
import com.family.heritage.vo.TimelineEventVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "时间轴")
@RestController
@RequestMapping("/v1/families/{familyId}")
@RequiredArgsConstructor
public class TimelineController {

    private final TimelineService timelineService;

    @Operation(summary = "已发布时间轴事件（?householdId= 分支筛选，?year=2026 年份精确筛选）")
    @GetMapping("/timeline")
    @FamilyRole(RoleType.MEMBER)
    public Result<PageResult<TimelineEventVO>> list(@PathVariable("familyId") Long familyId,
                                                    @RequestParam(required = false) Long householdId,
                                                    @RequestParam(required = false) Integer year,
                                                    @RequestParam(defaultValue = "1") long pageNo,
                                                    @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(timelineService.list(familyId, householdId, year, pageNo, pageSize));
    }

    @Operation(summary = "时间轴年份锚点（已通过事件的年份去重列表，降序）")
    @GetMapping("/timeline/years")
    @FamilyRole(RoleType.MEMBER)
    public Result<List<Integer>> listYears(@PathVariable("familyId") Long familyId) {
        return Result.ok(timelineService.listYears(familyId));
    }

    @Operation(summary = "投稿审核列表（家族管理员，status=PENDING/APPROVED/REJECTED/ALL）")
    @GetMapping("/timeline/pending")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<PageResult<TimelineEventVO>> listPending(@PathVariable("familyId") Long familyId,
                                                           @RequestParam(required = false, defaultValue = "PENDING") String status,
                                                           @RequestParam(defaultValue = "1") long pageNo,
                                                           @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(timelineService.listPending(familyId, status, pageNo, pageSize));
    }

    @Operation(summary = "投稿时间轴事件（全员可投稿，审核通过后展示）")
    @PostMapping("/timeline")
    @FamilyRole(RoleType.MEMBER)
    public Result<TimelineEventVO> submit(@PathVariable("familyId") Long familyId,
                                          @Valid @RequestBody TimelineEventSaveDTO dto) {
        return Result.ok(timelineService.submit(familyId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "审核事件（家族管理员）")
    @PostMapping("/timeline/{eventId}/review")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> review(@PathVariable("familyId") Long familyId,
                               @PathVariable("eventId") Long eventId,
                               @Valid @RequestBody ReviewDTO dto) {
        timelineService.review(familyId, eventId, dto.getAction(), dto.effectiveComment(), SecurityUtils.getUserId());
        return Result.ok();
    }

    @Operation(summary = "修改事件（家族管理员直接生效；其他成员生成提案待审核）")
    @PutMapping("/timeline/{eventId}")
    @FamilyRole(RoleType.MEMBER)
    public Result<TimelineEventVO> update(@PathVariable("familyId") Long familyId,
                                          @PathVariable("eventId") Long eventId,
                                          @Valid @RequestBody TimelineEventSaveDTO dto) {
        return Result.ok(timelineService.update(familyId, eventId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "删除事件（家族管理员直接删除；其他成员生成删除提案）")
    @DeleteMapping("/timeline/{eventId}")
    @FamilyRole(RoleType.MEMBER)
    public Result<Void> delete(@PathVariable("familyId") Long familyId,
                               @PathVariable("eventId") Long eventId) {
        timelineService.delete(familyId, eventId, SecurityUtils.getUserId());
        return Result.ok();
    }
}
