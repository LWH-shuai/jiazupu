package com.family.heritage.ai;

/**
 * AI 日额度限流（Redis / 内存双实现，跟随 app.redis-enabled）
 */
public interface AiRateLimiter {

    /**
     * 日计数限流：scene 维度 + 用户维度每日计数，超限返回 false
     */
    boolean allow(String scene, Long userId, int dailyLimit);
}
