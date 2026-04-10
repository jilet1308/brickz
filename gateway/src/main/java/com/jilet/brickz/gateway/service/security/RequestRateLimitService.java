package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.enumeration.constant.RedisKeyPrefix;
import com.jilet.brickz.imcache.service.RedisCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Generic Redis-backed IP rate limiter.
 * <p>
 * Each bucket is identified by a prefix (e.g. "register", "refresh") and the
 * client IP address. A sliding-window counter in Redis tracks the number of
 * requests within the configured window. When the counter exceeds the maximum
 * allowed requests, subsequent calls to {@link #isRateLimited} return {@code true}.
 */
@Service
@RequiredArgsConstructor
public class RequestRateLimitService {

    /**
     * Lua script for atomic increment + TTL initialisation.
     * <p>
     * KEYS[1] = rate-limit key
     * ARGV[1] = window TTL in seconds
     * <p>
     * Returns the request count after incrementing.
     * If the key is new, it is created with the given TTL.
     */
    private static final DefaultRedisScript<Long> INCREMENT_SCRIPT = new DefaultRedisScript<>();

    static {
        INCREMENT_SCRIPT.setResultType(Long.class);
        INCREMENT_SCRIPT.setScriptText("""
                local current = redis.call('INCR', KEYS[1])
                if current == 1 then
                    redis.call('EXPIRE', KEYS[1], ARGV[1])
                end
                return current
                """);
    }

    private final RedisCacheService redisCacheService;

    /**
     * Atomically increments the counter for the given bucket/clientIp pair and
     * returns {@code true} if the request count has exceeded {@code maxRequests}
     * within the {@code windowSeconds} window.
     *
     * @param bucket        logical name for the rate-limit bucket (e.g. "register", "refresh")
     * @param clientIp      the client's IP address
     * @param maxRequests   maximum allowed requests in the window
     * @param windowSeconds length of the sliding window in seconds
     * @return {@code true} if the caller is rate-limited
     */
    public boolean isRateLimited(String bucket, String clientIp, int maxRequests, long windowSeconds) {
        String key = redisKey(bucket, clientIp);
        Long current = redisCacheService.executeScript(
                INCREMENT_SCRIPT,
                List.of(key),
                Long.toString(Math.max(1L, windowSeconds))
        );
        return current != null && current > maxRequests;
    }

    private String redisKey(String bucket, String clientIp) {
        return RedisKeyPrefix.REQUEST_RATE_LIMIT + bucket + ":" + (clientIp == null ? "unknown" : clientIp);
    }
}

