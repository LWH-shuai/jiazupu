package com.family.heritage.controller;

import com.family.heritage.common.PageResult;
import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.BindPersonDTO;
import com.family.heritage.dto.CreateFamilyDTO;
import com.family.heritage.dto.GenerationCharsDTO;
import com.family.heritage.dto.JoinApplyDTO;
import com.family.heritage.dto.ReviewDTO;
import com.family.heritage.dto.TransferAdminDTO;
import com.family.heritage.dto.UpdateFamilyDTO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.FamilyService;
import com.family.heritage.vo.FamilyInviteVO;
import com.family.heritage.vo.FamilyMemberVO;
import com.family.heritage.vo.FamilySimpleVO;
import com.family.heritage.vo.FamilyVO;
import com.family.heritage.vo.JoinRequestVO;
import com.family.heritage.vo.MyBindingVO;
import com.family.heritage.vo.PendingCountVO;
import com.family.heritage.vo.MyRoleVO;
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
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "家族")
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class FamilyController {

    private final FamilyService familyService;

    @Operation(summary = "创建家族（创建者自动成为家族管理员）")
    @PostMapping("/families")
    public Result<FamilyVO> create(@Valid @RequestBody CreateFamilyDTO dto) {
        return Result.ok(familyService.create(dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "我的家族列表（我创建的 + 我加入的）")
    @GetMapping("/families/mine")
    public Result<List<FamilySimpleVO>> listMine() {
        return Result.ok(familyService.listMine(SecurityUtils.getUserId()));
    }

    @Operation(summary = "凭邀请码查询家族信息（加入前预览）")
    @GetMapping("/families/invite/{inviteCode}")
    public Result<FamilyInviteVO> getByInviteCode(@PathVariable("inviteCode") String inviteCode) {
        return Result.ok(familyService.getByInviteCode(inviteCode));
    }

    @Operation(summary = "家族详情")
    @GetMapping("/families/{familyId}")
    @FamilyRole(RoleType.MEMBER)
    public Result<FamilyVO> getDetail(@PathVariable("familyId") Long familyId) {
        return Result.ok(familyService.getDetail(familyId, SecurityUtils.getUserId()));
    }

    @Operation(summary = "编辑家族资料（家族管理员）")
    @PutMapping("/families/{familyId}")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> update(@PathVariable("familyId") Long familyId, @Valid @RequestBody UpdateFamilyDTO dto) {
        familyService.update(familyId, dto);
        return Result.ok();
    }

    @Operation(summary = "更新辈分字配置（家族管理员）")
    @PutMapping("/families/{familyId}/generation-chars")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> updateGenerationChars(@PathVariable("familyId") Long familyId,
                                              @Valid @RequestBody GenerationCharsDTO dto) {
        familyService.updateGenerationChars(familyId, dto.getGenerationChars(), dto.getGenerationBase());
        return Result.ok();
    }

    @Operation(summary = "上传/更换家族封面（家族管理员）")
    @PostMapping("/families/{familyId}/cover")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<String> updateCover(@PathVariable("familyId") Long familyId,
                                      @RequestParam("file") MultipartFile file) {
        return Result.ok(familyService.updateCover(familyId, file));
    }

    @Operation(summary = "解散家族（家族管理员），删除全部家族数据")
    @DeleteMapping("/families/{familyId}")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> dissolve(@PathVariable("familyId") Long familyId) {
        familyService.dissolve(familyId);
        return Result.ok();
    }

    @Operation(summary = "重置邀请码（家族管理员）")
    @PostMapping("/families/{familyId}/invite-code/reset")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<String> resetInviteCode(@PathVariable("familyId") Long familyId) {
        return Result.ok(familyService.resetInviteCode(familyId));
    }

    @Operation(summary = "我在该家族的角色")
    @GetMapping("/families/{familyId}/my-role")
    @FamilyRole(RoleType.MEMBER)
    public Result<MyRoleVO> getMyRole(@PathVariable("familyId") Long familyId) {
        return Result.ok(familyService.getMyRole(familyId, SecurityUtils.getUserId()));
    }

    @Operation(summary = "家族成员列表（通讯录）")
    @GetMapping("/families/{familyId}/members")
    @FamilyRole(RoleType.MEMBER)
    public Result<PageResult<FamilyMemberVO>> getMembers(@PathVariable("familyId") Long familyId,
                                                         @RequestParam(defaultValue = "1") long pageNo,
                                                         @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(familyService.getMembers(familyId, pageNo, pageSize));
    }

    @Operation(summary = "凭邀请码申请加入家族")
    @PostMapping("/families/{familyId}/join")
    public Result<Void> applyJoin(@PathVariable("familyId") Long familyId, @Valid @RequestBody JoinApplyDTO dto) {
        familyService.applyJoin(familyId, dto, SecurityUtils.getUserId());
        return Result.ok();
    }

    @Operation(summary = "入族申请列表（家族管理员）")
    @GetMapping("/families/{familyId}/join-requests")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<PageResult<JoinRequestVO>> listJoinRequests(@PathVariable("familyId") Long familyId,
                                                              @RequestParam(required = false) String status,
                                                              @RequestParam(defaultValue = "1") long pageNo,
                                                              @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(familyService.listJoinRequests(familyId, status, pageNo, pageSize));
    }

    @Operation(summary = "审核入族申请（家族管理员）")
    @PostMapping("/families/{familyId}/join-requests/{requestId}/review")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> reviewJoin(@PathVariable("familyId") Long familyId,
                                   @PathVariable("requestId") Long requestId,
                                   @Valid @RequestBody ReviewDTO dto) {
        familyService.reviewJoin(familyId, requestId, dto.getAction(), dto.effectiveComment(), SecurityUtils.getUserId());
        return Result.ok();
    }

    @Operation(summary = "绑定/修改我的谱系人物与辈分（成员自行操作）")
    @PutMapping("/families/{familyId}/my-binding")
    @FamilyRole(RoleType.MEMBER)
    public Result<Void> bindPerson(@PathVariable("familyId") Long familyId, @Valid @RequestBody BindPersonDTO dto) {
        familyService.bindPerson(familyId, dto, SecurityUtils.getUserId());
        return Result.ok();
    }

    @Operation(summary = "我绑定的谱系人物（未绑定时为 null）")
    @GetMapping("/families/{familyId}/my-binding")
    @FamilyRole(RoleType.MEMBER)
    public Result<MyBindingVO> getMyBinding(@PathVariable("familyId") Long familyId) {
        return Result.ok(familyService.getMyBinding(familyId, SecurityUtils.getUserId()));
    }

    @Operation(summary = "解除谱系人物绑定（成员自行操作）")
    @DeleteMapping("/families/{familyId}/my-binding")
    @FamilyRole(RoleType.MEMBER)
    public Result<Void> unbindPerson(@PathVariable("familyId") Long familyId) {
        familyService.unbindPerson(familyId, SecurityUtils.getUserId());
        return Result.ok();
    }

    @Operation(summary = "移出成员（家族管理员）")
    @DeleteMapping("/families/{familyId}/members/{userId}")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> removeMember(@PathVariable("familyId") Long familyId,
                                     @PathVariable("userId") Long userId) {
        familyService.removeMember(familyId, userId);
        return Result.ok();
    }

    @Operation(summary = "转让家族管理员（现任管理员操作，转让后自己降为普通成员）")
    @PostMapping("/families/{familyId}/transfer-admin")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> transferAdmin(@PathVariable("familyId") Long familyId,
                                      @Valid @RequestBody TransferAdminDTO dto) {
        familyService.transferAdmin(familyId, SecurityUtils.getUserId(), dto.getTargetUserId());
        return Result.ok();
    }

    @Operation(summary = "审核中心待审数量聚合（家族管理员角标：入族申请/时间轴/藏品/提案）")
    @GetMapping("/families/{familyId}/admin/pending-count")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<PendingCountVO> pendingCount(@PathVariable("familyId") Long familyId) {
        return Result.ok(familyService.pendingCount(familyId));
    }
}
