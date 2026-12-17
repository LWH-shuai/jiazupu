package com.family.heritage.controller;

import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.DivorceDTO;
import com.family.heritage.dto.MarriageSaveDTO;
import com.family.heritage.dto.MergePersonDTO;
import com.family.heritage.dto.PersonSaveDTO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.GenealogyService;
import com.family.heritage.vo.GenealogyVO;
import com.family.heritage.vo.MarriageVO;
import com.family.heritage.vo.PersonVO;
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

@Tag(name = "族谱")
@RestController
@RequestMapping("/v1/families/{familyId}")
@RequiredArgsConstructor
public class GenealogyController {

    private final GenealogyService genealogyService;

    @Operation(summary = "族谱全树数据（?householdId= 可按分支过滤；Web G6 与小程序共用）")
    @GetMapping("/genealogy")
    @FamilyRole(RoleType.MEMBER)
    public Result<GenealogyVO> getTree(@PathVariable("familyId") Long familyId,
                                       @RequestParam(required = false) Long householdId) {
        return Result.ok(genealogyService.getTree(familyId, householdId));
    }

    @Operation(summary = "新增族人（家庭管理员仅本分支，家族管理员全家族）")
    @PostMapping("/persons")
    @FamilyRole(RoleType.HOUSEHOLD_ADMIN)
    public Result<PersonVO> addPerson(@PathVariable("familyId") Long familyId,
                                      @Valid @RequestBody PersonSaveDTO dto) {
        return Result.ok(genealogyService.addPerson(familyId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "编辑族人（普通成员仅可修改自己绑定的谱系人物）")
    @PutMapping("/persons/{personId}")
    @FamilyRole(RoleType.MEMBER)
    public Result<PersonVO> updatePerson(@PathVariable("familyId") Long familyId,
                                         @PathVariable("personId") Long personId,
                                         @Valid @RequestBody PersonSaveDTO dto) {
        return Result.ok(genealogyService.updatePerson(familyId, personId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "删除族人（有后代的人物禁止删除）")
    @DeleteMapping("/persons/{personId}")
    @FamilyRole(RoleType.HOUSEHOLD_ADMIN)
    public Result<Void> deletePerson(@PathVariable("familyId") Long familyId,
                                     @PathVariable("personId") Long personId) {
        genealogyService.deletePerson(familyId, personId);
        return Result.ok();
    }

    @Operation(summary = "新增配偶关系")
    @PostMapping("/marriages")
    @FamilyRole(RoleType.HOUSEHOLD_ADMIN)
    public Result<MarriageVO> addMarriage(@PathVariable("familyId") Long familyId,
                                          @Valid @RequestBody MarriageSaveDTO dto) {
        return Result.ok(genealogyService.addMarriage(familyId, dto));
    }

    @Operation(summary = "编辑配偶关系")
    @PutMapping("/marriages/{marriageId}")
    @FamilyRole(RoleType.HOUSEHOLD_ADMIN)
    public Result<MarriageVO> updateMarriage(@PathVariable("familyId") Long familyId,
                                             @PathVariable("marriageId") Long marriageId,
                                             @Valid @RequestBody MarriageSaveDTO dto) {
        return Result.ok(genealogyService.updateMarriage(familyId, marriageId, dto));
    }

    @Operation(summary = "删除配偶关系")
    @DeleteMapping("/marriages/{marriageId}")
    @FamilyRole(RoleType.HOUSEHOLD_ADMIN)
    public Result<Void> deleteMarriage(@PathVariable("familyId") Long familyId,
                                       @PathVariable("marriageId") Long marriageId) {
        genealogyService.deleteMarriage(familyId, marriageId);
        return Result.ok();
    }

    @Operation(summary = "离婚（移除夫妻一方：逻辑删除人物、清子女血缘引用、删除婚姻、解绑账号）")
    @PostMapping("/marriages/{marriageId}/divorce")
    @FamilyRole(RoleType.HOUSEHOLD_ADMIN)
    public Result<Void> divorceMarriage(@PathVariable("familyId") Long familyId,
                                        @PathVariable("marriageId") Long marriageId,
                                        @Valid @RequestBody DivorceDTO dto) {
        genealogyService.divorceMarriage(familyId, marriageId, dto.getRemovePersonId());
        return Result.ok();
    }

    @Operation(summary = "人物合并（把 source 并入 target：迁移子女/婚姻/绑定，被并者进回收站）")
    @PostMapping("/persons/{personId}/merge")
    @FamilyRole(RoleType.HOUSEHOLD_ADMIN)
    public Result<Void> mergePerson(@PathVariable("familyId") Long familyId,
                                    @PathVariable("personId") Long personId,
                                    @Valid @RequestBody MergePersonDTO dto) {
        genealogyService.mergePerson(familyId, personId, dto.getTargetPersonId(), SecurityUtils.getUserId());
        return Result.ok();
    }

    @Operation(summary = "回收站：已删除人物列表")
    @GetMapping("/persons/recycle-bin")
    @FamilyRole(RoleType.HOUSEHOLD_ADMIN)
    public Result<List<PersonVO>> recycleBin(@PathVariable("familyId") Long familyId) {
        return Result.ok(genealogyService.listRecycleBin(familyId));
    }

    @Operation(summary = "回收站恢复人物")
    @PutMapping("/persons/{personId}/restore")
    @FamilyRole(RoleType.HOUSEHOLD_ADMIN)
    public Result<Void> restorePerson(@PathVariable("familyId") Long familyId,
                                      @PathVariable("personId") Long personId) {
        genealogyService.restorePerson(familyId, personId);
        return Result.ok();
    }
}
