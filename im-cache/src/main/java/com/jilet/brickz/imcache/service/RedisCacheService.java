package com.jilet.brickz.imcache.service;

import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;

public interface RedisCacheService {

    void put(String key, String value);

    void putWithTtl(String key, String value, Duration ttl);

    void putWithTtl(String key, String value, long timeout, TimeUnit unit);

    String get(String key);

    boolean exists(String key);

    boolean delete(String key);

    long deleteAll(Collection<String> keys);

    Long getExpire(String key, TimeUnit unit);

    <T> T executeScript(DefaultRedisScript<T> script, List<String> keys, String... args);
}

