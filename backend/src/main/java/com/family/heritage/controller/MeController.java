package com.family.heritage.controller;

import com.family.heritage.common.PageResult;
import com.family.heritage.common.Result;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.service.FamilyService;
import com.family.heritage.service.MuseumService;
import com.family.heritage.service.TimelineService;
import com.family.heritage.vo.JoinRequestVO;
import com.family.heritage.vo.MuseumItemVO;
import com.family.heritage.vo.TimelineEventVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "个人中心")
@RestController
@RequestMapping("/v1/me")
@RequiredArgsConstructor
public class MeController {

    private final FamilyService familyService;
    private final TimelineService timelineService;
    private final MuseumService museumService;

    @Operation(summary = "我的入族申请记录")
    @GetMapping("/join-requests")
    public Result<PageResult<JoinRequestVO>> myJoinRequests(@RequestParam(defaultValue = "1") long pageNo,
                                                            @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(familyService.listMyJoinRequests(SecurityUtils.getUserId(), pageNo, pageSize));
    }

    @Operation(summary = "我的时间轴投稿记录（含审核状态）")
    @GetMapping("/timeline-submissions")
    public Result<PageResult<TimelineEventVO>> myTimelineSubmissions(@RequestParam(defaultValue = "1") long pageNo,
                                                                     @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(timelineService.listMine(SecurityUtils.getUserId(), pageNo, pageSize));
    }

    @Operation(summary = "我的博物馆投稿记录（含审核状态）")
    @GetMapping("/museum-submissions")
    public Result<PageResult<MuseumItemVO>> myMuseumSubmissions(@RequestParam(defaultValue = "1") long pageNo,
                                                                @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(museumService.listMine(SecurityUtils.getUserId(), pageNo, pageSize));
    }
}
