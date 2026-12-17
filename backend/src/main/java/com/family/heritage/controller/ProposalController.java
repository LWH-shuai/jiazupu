package com.family.heritage.controller;

import com.family.heritage.common.PageResult;
import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.ReviewDTO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.ProposalService;
import com.family.heritage.vo.ProposalVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "编辑提案（审核中心）")
@RestController
@RequestMapping("/v1/families/{familyId}")
@RequiredArgsConstructor
public class ProposalController {

    private final ProposalService proposalService;

    @Operation(summary = "提案列表（?status=PENDING/APPROVED/REJECTED，家族管理员）")
    @GetMapping("/proposals")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<PageResult<ProposalVO>> list(@PathVariable("familyId") Long familyId,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(defaultValue = "1") long pageNo,
                                               @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(proposalService.list(familyId, status, pageNo, pageSize));
    }

    @Operation(summary = "审核提案（通过后事务内应用到目标内容）")
    @PostMapping("/proposals/{proposalId}/review")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> review(@PathVariable("familyId") Long familyId,
                               @PathVariable("proposalId") Long proposalId,
                               @Valid @RequestBody ReviewDTO dto) {
        proposalService.review(familyId, proposalId, dto.getAction(), dto.effectiveComment(), SecurityUtils.getUserId());
        return Result.ok();
    }
}
