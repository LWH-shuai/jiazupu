package com.family.heritage.ai.impl;

import com.family.heritage.ai.AiRateLimiter;
import com.family.heritage.ai.AiTaskStore;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Redis 版 AI 状态存储（服务器环境）：日额度计数 + ASR 任务映射
 */
@Component
@ConditionalOnProperty(name = "app.redis-enabled", havingValue = "true")
@RequiredArgsConstructor
public class RedisAiState implements AiRateLimiter, AiTaskStore {

    private static final String CNT_PREFIX = "ai:cnt:";
    private static final String TASK_PREFIX = "ai:asr:task:";
    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;

    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean allow(String scene, Long userId, int dailyLimit) {
        if (dailyLimit <= 0) {
            return true;
        }
        String key = CNT_PREFIX + scene + ":" + LocalDate.now().format(DAY) + ":" + userId;
        Long cnt = redisTemplate.opsForValue().increment(key);
        if (cnt != null && cnt == 1L) {
            redisTemplate.expire(key, Duration.ofHours(48));
        }
        return cnt != null && cnt <= dailyLimit;
    }

    @Override
    public void putTask(Long taskId, Long itemId) {
        redisTemplate.opsForValue().set(TASK_PREFIX + taskId, String.valueOf(itemId), Duration.ofHours(24));
    }

    @Override
    public Long getTask(Long taskId) {
        String value = redisTemplate.opsForValue().get(TASK_PREFIX + taskId);
        try {
            return value == null ? null : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
