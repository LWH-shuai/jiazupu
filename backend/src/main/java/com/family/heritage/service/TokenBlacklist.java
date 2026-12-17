package com.family.heritage.service;

/**
 * 登出 token 黑名单抽象：本地开发用内存实现，服务器环境用 Redis 实现
 */
public interface TokenBlacklist {

    void add(String token, long ttlSeconds);

    boolean contains(String token);
}
