package com.family.heritage.service.impl;

import com.family.heritage.service.TokenBlacklist;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Redis 版 token 黑名单（服务器环境）
 */
@Component
@ConditionalOnProperty(name = "app.redis-enabled", havingValue = "true")
@RequiredArgsConstructor
public class RedisTokenBlacklist implements TokenBlacklist {

    private static final String KEY_PREFIX = "auth:blacklist:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public void add(String token, long ttlSeconds) {
        redisTemplate.opsForValue().set(KEY_PREFIX + token, "1", Duration.ofSeconds(ttlSeconds));
    }

    @Override
    public boolean contains(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + token));
    }
}
