package com.family.heritage.service.impl;

import com.family.heritage.service.TokenBlacklist;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存版 token 黑名单（本地开发，无 Redis 时使用）
 */
@Component
@ConditionalOnProperty(name = "app.redis-enabled", havingValue = "false")
public class InMemoryTokenBlacklist implements TokenBlacklist {

    private final Map<String, Long> store = new ConcurrentHashMap<>();

    @Override
    public void add(String token, long ttlSeconds) {
        store.put(token, System.currentTimeMillis() + ttlSeconds * 1000);
    }

    @Override
    public boolean contains(String token) {
        Long expireAt = store.get(token);
        if (expireAt == null) {
            return false;
        }
        if (expireAt < System.currentTimeMillis()) {
            store.remove(token);
            return false;
        }
        return true;
    }
}
