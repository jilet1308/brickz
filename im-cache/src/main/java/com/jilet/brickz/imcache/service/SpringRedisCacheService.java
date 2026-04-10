package com.jilet.brickz.imcache.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class SpringRedisCacheService implements RedisCacheService {

    private final StringRedisTemplate redisTemplate;

    public SpringRedisCacheService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void put(String key, String value) {
        redisTemplate.opsForValue().set(key, value);
    }

    @Override
    public void putWithTtl(String key, String value, Duration ttl) {
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            return;
        }
        redisTemplate.opsForValue().set(key, value, ttl);
    }

    @Override
    public void putWithTtl(String key, String value, long timeout, TimeUnit unit) {
        if (timeout <= 0 || unit == null) {
            return;
        }
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    @Override
    public String get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    @Override
    public boolean exists(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    @Override
    public boolean delete(String key) {
        return Boolean.TRUE.equals(redisTemplate.delete(key));
    }

    @Override
    public long deleteAll(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return 0L;
        }
        Long deleted = redisTemplate.delete(keys);
        return deleted == null ? 0L : deleted;
    }

    @Override
    public Long getExpire(String key, TimeUnit unit) {
        return redisTemplate.getExpire(key, unit);
    }

    @Override
    public <T> T executeScript(DefaultRedisScript<T> script, List<String> keys, String... args) {
        Objects.requireNonNull(script, "script must not be null");
        List<String> safeKeys = keys == null ? List.of() : keys;
        Object[] safeArgs = args == null ? new Object[0] : args;
        return redisTemplate.execute(script, safeKeys, safeArgs);
    }
}


