package com.family.heritage.controller;

import com.family.heritage.ai.AiHistoryPolishService;
import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.FamilyHistoryEditDTO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.FamilyHistoryService;
import com.family.heritage.vo.FamilyHistoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "家族历史")
@RestController
@RequestMapping("/v1/families/{familyId}")
@RequiredArgsConstructor
public class FamilyHistoryController {

    private final FamilyHistoryService familyHistoryService;
    private final AiHistoryPolishService aiHistoryPolishService;

    @Operation(summary = "家族历史当前生效版本")
    @GetMapping("/history")
    @FamilyRole(RoleType.MEMBER)
    public Result<FamilyHistoryVO> get(@PathVariable("familyId") Long familyId) {
        return Result.ok(familyHistoryService.get(familyId));
    }

    @Operation(summary = "家族管理员直接编辑（立即生效，版本 +1）")
    @PutMapping("/history")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<FamilyHistoryVO> updateDirect(@PathVariable("familyId") Long familyId,
                                                @Valid @RequestBody FamilyHistoryEditDTO dto) {
        return Result.ok(familyHistoryService.updateDirect(familyId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "成员提交编辑提案（家族管理员审核通过后生效）")
    @PostMapping("/history/edits")
    @FamilyRole(RoleType.MEMBER)
    public Result<Void> submitEdit(@PathVariable("familyId") Long familyId,
                                   @Valid @RequestBody FamilyHistoryEditDTO dto) {
        familyHistoryService.submitEdit(familyId, dto, SecurityUtils.getUserId());
        return Result.ok();
    }

    @Operation(summary = "AI 优化家族史（仅家族管理员；返回优化后文本，不落库）")
    @PostMapping("/history/ai-polish")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<String> aiPolish(@PathVariable("familyId") Long familyId,
                                   @Valid @RequestBody FamilyHistoryEditDTO dto) {
        return Result.ok(aiHistoryPolishService.polish(SecurityUtils.getUserId(), familyId, dto.getContent()));
    }
}
