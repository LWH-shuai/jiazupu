package com.family.heritage.ai;

import com.family.heritage.ai.dto.ChatRequest;
import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI 能力接口：人物小传 / 家族问答（SSE 流式）
 */
@Tag(name = "AI 能力")
@RestController
@RequestMapping("/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiBioService aiBioService;
    private final AiChatService aiChatService;

    @Operation(summary = "AI 生成人物生平小传（家庭管理员及以上）")
    @PostMapping("/persons/{personId}/biography")
    public Result<String> generateBiography(@PathVariable("personId") Long personId) {
        return Result.ok(aiBioService.generate(SecurityUtils.getUserId(), personId));
    }

    @Operation(summary = "家族问答助手（SSE 流式，data 事件：{delta}/{error}/[DONE]）")
    @PostMapping(value = "/families/{familyId}/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @FamilyRole(RoleType.MEMBER)
    public SseEmitter chatStream(@PathVariable("familyId") Long familyId,
                                 @RequestBody(required = false) ChatRequest request) {
        return aiChatService.chat(SecurityUtils.getUserId(), familyId, request);
    }
}
