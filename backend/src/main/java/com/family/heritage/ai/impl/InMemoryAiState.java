package com.family.heritage.ai.impl;

import com.family.heritage.ai.AiRateLimiter;
import com.family.heritage.ai.AiTaskStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存版 AI 状态存储（本地开发，无 Redis 时使用）：日额度计数 + ASR 任务映射
 */
@Component
@ConditionalOnProperty(name = "app.redis-enabled", havingValue = "false")
public class InMemoryAiState implements AiRateLimiter, AiTaskStore {

    /** 计数器：key → [expireAtMillis, count] */
    private final Map<String, long[]> counters = new ConcurrentHashMap<>();
    /** 任务：taskId → [expireAtMillis, itemId] */
    private final Map<Long, long[]> tasks = new ConcurrentHashMap<>();

    @Override
    public boolean allow(String scene, Long userId, int dailyLimit) {
        if (dailyLimit <= 0) {
            return true;
        }
        String key = scene + ":" + userId;
        long now = System.currentTimeMillis();
        long expireAt = now + Duration.ofHours(48).toMillis();
        long[] slot = counters.compute(key, (k, old) -> {
            if (old == null || old[0] < now) {
                return new long[]{expireAt, 1};
            }
            old[1]++;
            return old;
        });
        return slot[1] <= dailyLimit;
    }

    @Override
    public void putTask(Long taskId, Long itemId) {
        tasks.put(taskId, new long[]{System.currentTimeMillis() + Duration.ofHours(24).toMillis(), itemId});
    }

    @Override
    public Long getTask(Long taskId) {
        long[] slot = tasks.get(taskId);
        if (slot == null) {
            return null;
        }
        if (slot[0] < System.currentTimeMillis()) {
            tasks.remove(taskId);
            return null;
        }
        return slot[1];
    }
}
