package com.family.heritage.ai;

/**
 * ASR 任务映射存储：taskId → museum_item.id（用于轮询时校验归属并落库）
 */
public interface AiTaskStore {

    void putTask(Long taskId, Long itemId);

    Long getTask(Long taskId);
}
