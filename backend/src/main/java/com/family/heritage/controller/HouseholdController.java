package com.family.heritage.controller;

import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.AppointAdminDTO;
import com.family.heritage.dto.CreateHouseholdDTO;
import com.family.heritage.dto.UpdateHouseholdDTO;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.HouseholdService;
import com.family.heritage.vo.HouseholdVO;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "分户")
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class HouseholdController {

    private final HouseholdService householdService;

    @Operation(summary = "家庭分支列表（成员可见）")
    @GetMapping("/families/{familyId}/households")
    @FamilyRole(RoleType.MEMBER)
    public Result<List<HouseholdVO>> list(@PathVariable("familyId") Long familyId) {
        return Result.ok(householdService.list(familyId));
    }

    @Operation(summary = "创建家庭分支（家族管理员）")
    @PostMapping("/families/{familyId}/households")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<HouseholdVO> create(@PathVariable("familyId") Long familyId,
                                      @Valid @RequestBody CreateHouseholdDTO dto) {
        return Result.ok(householdService.create(familyId, dto));
    }

    @Operation(summary = "编辑家庭分支（家族管理员）")
    @PutMapping("/households/{householdId}")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> update(@PathVariable("householdId") Long householdId,
                               @Valid @RequestBody UpdateHouseholdDTO dto) {
        householdService.update(householdId, dto);
        return Result.ok();
    }

    @Operation(summary = "删除家庭分支（家族管理员，分支为空才可删除）")
    @DeleteMapping("/households/{householdId}")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> delete(@PathVariable("householdId") Long householdId) {
        householdService.delete(householdId);
        return Result.ok();
    }

    @Operation(summary = "任免家庭管理员（家族管理员；householdId 为 null 表示撤销）")
    @PostMapping("/families/{familyId}/admins")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> appointAdmin(@PathVariable("familyId") Long familyId,
                                     @Valid @RequestBody AppointAdminDTO dto) {
        householdService.appointAdmin(familyId, dto);
        return Result.ok();
    }
}
