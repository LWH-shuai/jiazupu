package com.family.heritage.controller;

import com.family.heritage.common.PageResult;
import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.MessageSaveDTO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.MessageService;
import com.family.heritage.vo.MessageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "留言墙")
@RestController
@RequestMapping("/v1/families/{familyId}")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @Operation(summary = "留言列表（全员可见）")
    @GetMapping("/messages")
    @FamilyRole(RoleType.MEMBER)
    public Result<PageResult<MessageVO>> list(@PathVariable("familyId") Long familyId,
                                              @RequestParam(defaultValue = "1") long pageNo,
                                              @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(messageService.list(familyId, SecurityUtils.getUserId(), pageNo, pageSize));
    }

    @Operation(summary = "留言（全员）")
    @PostMapping("/messages")
    @FamilyRole(RoleType.MEMBER)
    public Result<MessageVO> add(@PathVariable("familyId") Long familyId,
                                 @Valid @RequestBody MessageSaveDTO dto) {
        return Result.ok(messageService.add(familyId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "删除留言（家族管理员）")
    @DeleteMapping("/messages/{messageId}")
    @FamilyRole(RoleType.FAMILY_ADMIN)
    public Result<Void> delete(@PathVariable("familyId") Long familyId,
                               @PathVariable("messageId") Long messageId) {
        messageService.delete(familyId, messageId);
        return Result.ok();
    }
}
