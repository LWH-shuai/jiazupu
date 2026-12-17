package com.family.heritage.controller;

import com.family.heritage.common.PageResult;
import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.NoticeSaveDTO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.NoticeService;
import com.family.heritage.vo.NoticeVO;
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

@Tag(name = "公告")
@RestController
@RequestMapping("/v1/families/{familyId}")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "公告列表（全员可见，置顶优先）")
    @GetMapping("/notices")
    @FamilyRole(RoleType.MEMBER)
    public Result<PageResult<NoticeVO>> list(@PathVariable("familyId") Long familyId,
                                             @RequestParam(defaultValue = "1") long pageNo,
                                             @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(noticeService.list(familyId, pageNo, pageSize));
    }

    @Operation(summary = "发布公告（家族管理员）")
    @PostMapping("/notices")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<NoticeVO> create(@PathVariable("familyId") Long familyId,
                                   @Valid @RequestBody NoticeSaveDTO dto) {
        return Result.ok(noticeService.create(familyId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "编辑公告（家族管理员）")
    @PutMapping("/notices/{noticeId}")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> update(@PathVariable("familyId") Long familyId,
                               @PathVariable("noticeId") Long noticeId,
                               @Valid @RequestBody NoticeSaveDTO dto) {
        noticeService.update(familyId, noticeId, dto);
        return Result.ok();
    }

    @Operation(summary = "删除公告（家族管理员）")
    @DeleteMapping("/notices/{noticeId}")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> delete(@PathVariable("familyId") Long familyId,
                               @PathVariable("noticeId") Long noticeId) {
        noticeService.delete(familyId, noticeId);
        return Result.ok();
    }
}
