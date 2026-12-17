package com.family.heritage.ai.dto;

import java.util.List;

/**
 * 家族问答请求：无状态多轮，前端携带最近若干轮历史
 */
public record ChatRequest(List<Msg> messages) {

    public record Msg(String role, String content) {}
}
