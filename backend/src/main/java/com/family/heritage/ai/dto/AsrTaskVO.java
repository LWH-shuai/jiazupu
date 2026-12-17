package com.family.heritage.ai.dto;

/**
 * ASR 转写任务状态：doing / done / failed
 */
public record AsrTaskVO(String status, String transcript) {
}
