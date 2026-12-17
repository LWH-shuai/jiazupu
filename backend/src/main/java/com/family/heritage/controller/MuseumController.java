package com.family.heritage.controller;

import com.family.heritage.common.PageResult;
import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.MuseumItemSaveDTO;
import com.family.heritage.dto.ReviewDTO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.MuseumService;
import com.family.heritage.vo.MuseumItemVO;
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

@Tag(name = "家史博物馆")
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class MuseumController {

    private final MuseumService museumService;

    @Operation(summary = "已收录藏品（三维筛选：?type=photo&householdId=&year=2026）")
    @GetMapping("/families/{familyId}/museum")
    @FamilyRole(RoleType.MEMBER)
    public Result<PageResult<MuseumItemVO>> list(@PathVariable("familyId") Long familyId,
                                                 @RequestParam(required = false) String type,
                                                 @RequestParam(required = false) Long householdId,
                                                 @RequestParam(required = false) Integer year,
                                                 @RequestParam(defaultValue = "1") long pageNo,
                                                 @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(museumService.list(familyId, type, householdId, year, pageNo, pageSize));
    }

    @Operation(summary = "藏品审核列表（家族管理员，status=PENDING/APPROVED/REJECTED/ALL）")
    @GetMapping("/families/{familyId}/museum/pending")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<PageResult<MuseumItemVO>> listPending(@PathVariable("familyId") Long familyId,
                                                        @RequestParam(required = false, defaultValue = "PENDING") String status,
                                                        @RequestParam(defaultValue = "1") long pageNo,
                                                        @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(museumService.listPending(familyId, status, pageNo, pageSize));
    }

    @Operation(summary = "藏品详情（含媒体文件，浏览数 +1）")
    @GetMapping("/families/{familyId}/museum-items/{itemId}")
    @FamilyRole(RoleType.MEMBER)
    public Result<MuseumItemVO> getDetail(@PathVariable("familyId") Long familyId,
                                          @PathVariable("itemId") Long itemId) {
        return Result.ok(museumService.getDetail(familyId, itemId));
    }

    @Operation(summary = "投稿藏品（文件先上传拿 storageKey 再提交）")
    @PostMapping("/families/{familyId}/museum")
    @FamilyRole(RoleType.MEMBER)
    public Result<MuseumItemVO> submit(@PathVariable("familyId") Long familyId,
                                       @Valid @RequestBody MuseumItemSaveDTO dto) {
        return Result.ok(museumService.submit(familyId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "审核藏品（家族管理员）")
    @PostMapping("/families/{familyId}/museum-items/{itemId}/review")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> review(@PathVariable("familyId") Long familyId,
                               @PathVariable("itemId") Long itemId,
                               @Valid @RequestBody ReviewDTO dto) {
        museumService.review(familyId, itemId, dto.getAction(), dto.effectiveComment(), SecurityUtils.getUserId());
        return Result.ok();
    }

    @Operation(summary = "修改藏品（家族管理员直接生效；其他成员生成提案）")
    @PutMapping("/families/{familyId}/museum-items/{itemId}")
    @FamilyRole(RoleType.MEMBER)
    public Result<MuseumItemVO> update(@PathVariable("familyId") Long familyId,
                                       @PathVariable("itemId") Long itemId,
                                       @Valid @RequestBody MuseumItemSaveDTO dto) {
        return Result.ok(museumService.update(familyId, itemId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "删除藏品（家族管理员直接删除；其他成员生成删除提案）")
    @DeleteMapping("/families/{familyId}/museum-items/{itemId}")
    @FamilyRole(RoleType.MEMBER)
    public Result<Void> delete(@PathVariable("familyId") Long familyId,
                               @PathVariable("itemId") Long itemId) {
        museumService.delete(familyId, itemId, SecurityUtils.getUserId());
        return Result.ok();
    }
}
