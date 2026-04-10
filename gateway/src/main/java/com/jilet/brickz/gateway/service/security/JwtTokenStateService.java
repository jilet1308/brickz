package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.enumeration.constant.RedisKeyPrefix;
import com.jilet.brickz.imcache.service.RedisCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Lazy(false)
public class JwtTokenStateService {

    private static final DefaultRedisScript<Long> ATOMIC_ROTATE_SCRIPT = new DefaultRedisScript<>();

    static {
        ATOMIC_ROTATE_SCRIPT.setResultType(Long.class);
        ATOMIC_ROTATE_SCRIPT.setScriptText("""
                if redis.call('EXISTS', KEYS[1]) == 1 then
                    return 0
                end

                local active = redis.call('GET', KEYS[2])
                if active ~= ARGV[1] then
                    redis.call('SET', KEYS[1], '1', 'PX', ARGV[5])
                    redis.call('DEL', KEYS[2])
                    return 0
                end

                redis.call('SET', KEYS[2], ARGV[2], 'PX', ARGV[3])
                if tonumber(ARGV[4]) > 0 then
                    redis.call('SET', KEYS[3], '1', 'PX', ARGV[4])
                end

                return 1
                """
        );
    }

    private final RedisCacheService redisCacheService;

    public void blacklist(String tokenId, Instant expiresAt) {
        setWithTtl(RedisKeyPrefix.JWT_BLACKLIST + tokenId, "1", expiresAt);
    }

    public boolean isBlacklisted(String tokenId) {
        return redisCacheService.exists(RedisKeyPrefix.JWT_BLACKLIST + tokenId);
    }

    public void registerRefreshTokenFamily(String familyId, String refreshTokenId, Instant familyExpiresAt) {
        setWithTtl(RedisKeyPrefix.JWT_FAMILY_ACTIVE_REFRESH + familyId, refreshTokenId, familyExpiresAt);
    }

    public boolean isRefreshTokenUsable(String familyId, String refreshTokenId) {
        if (isFamilyInvalidated(familyId)) {
            return false;
        }

        String activeRefresh = redisCacheService.get(RedisKeyPrefix.JWT_FAMILY_ACTIVE_REFRESH + familyId);
        return refreshTokenId.equals(activeRefresh);
    }

    public boolean rotateRefreshToken(
            String familyId,
            String currentRefreshTokenId,
            String nextRefreshTokenId,
            Instant nextFamilyExpiresAt,
            Instant currentRefreshExpiresAt
    ) {
        long nextFamilyTtlMs = Duration.between(Instant.now(), nextFamilyExpiresAt).toMillis();
        if (nextFamilyTtlMs <= 0) {
            return false;
        }

        long currentRefreshTtlMs = Duration.between(Instant.now(), currentRefreshExpiresAt).toMillis();
        String invalidatedKey = RedisKeyPrefix.JWT_FAMILY_INVALIDATED + familyId;
        String activeRefreshKey = RedisKeyPrefix.JWT_FAMILY_ACTIVE_REFRESH + familyId;
        String blacklistKey = RedisKeyPrefix.JWT_BLACKLIST + currentRefreshTokenId;

        Long result = redisCacheService.executeScript(
                ATOMIC_ROTATE_SCRIPT,
                List.of(invalidatedKey, activeRefreshKey, blacklistKey),
                currentRefreshTokenId,
                nextRefreshTokenId,
                Long.toString(nextFamilyTtlMs),
                Long.toString(Math.max(0L, currentRefreshTtlMs)),
                Long.toString(nextFamilyTtlMs)
        );

        return Long.valueOf(1L).equals(result);
    }

    public void invalidateFamily(String familyId, Instant expiresAt) {
        setWithTtl(RedisKeyPrefix.JWT_FAMILY_INVALIDATED + familyId, "1", expiresAt);
        redisCacheService.delete(RedisKeyPrefix.JWT_FAMILY_ACTIVE_REFRESH + familyId);
    }

    public boolean isFamilyInvalidated(String familyId) {
        return redisCacheService.exists(RedisKeyPrefix.JWT_FAMILY_INVALIDATED + familyId);
    }

    private void setWithTtl(String key, String value, Instant expiresAt) {
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }

        redisCacheService.putWithTtl(key, value, ttl);
    }
}

