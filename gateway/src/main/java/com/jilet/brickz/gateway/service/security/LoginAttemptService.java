package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.enumeration.constant.RedisKeyPrefix;
import com.jilet.brickz.gateway.repository.security.AccountRepository;
import com.jilet.brickz.imcache.service.RedisCacheService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Log4j2
@Service
@RefreshScope
public class LoginAttemptService {

    /**
     * Progressive lockout durations in seconds.
     * Tier 0 → 3 min, Tier 1 → 10 min, Tier 2 → 30 min, Tier 3 → 1 hr, Tier 4 → 1 day.
     * Beyond Tier 4, the account is permanently locked in the database until email. --- TODO: or sms validation.
     */
    private static final long[] LOCKOUT_DURATIONS_SECONDS = {
            3L * 60,       // 3 minutes
            10L * 60,      // 10 minutes
            30L * 60,      // 30 minutes
            60L * 60,      // 1 hour
            24L * 60 * 60  // 1 day
    };

    /**
     * How long the lockout tier key is retained in Redis after a lockout expires.
     * This must be longer than the longest lockout duration so the tier survives
     * between lockout windows. Set to 25 hours. So that it is longer than a day
     * which is the maximum lockout before the perma lock.
     */
    private static final long TIER_RETENTION_SECONDS = 25L * 60 * 60;

    /**
     * Lua script for atomic record-failure + check-blocked.
     * <p>
     * KEYS[1] = the attempts key for this principal
     * ARGV[1] = window TTL in seconds
     * <p>
     * Returns the failure count after incrementing.
     * If the key does not exist yet, it is created with TTL = window.
     */
    private static final DefaultRedisScript<Long> RECORD_FAILURE_SCRIPT = new DefaultRedisScript<>();

    static {
        RECORD_FAILURE_SCRIPT.setResultType(Long.class);
        RECORD_FAILURE_SCRIPT.setScriptText("""
                local current = redis.call('INCR', KEYS[1])
                if current == 1 then
                    redis.call('EXPIRE', KEYS[1], ARGV[1])
                end
                return current
                """
        );
    }

    private final RedisCacheService redisCacheService;
    private final AccountRepository accountRepository;
    private final int maxFailures;
    private final long windowSeconds;

    public LoginAttemptService(
            RedisCacheService redisCacheService,
            AccountRepository accountRepository,
            @Value("${brickz.security.login-rate-limit.max-failures:5}") int maxFailures,
            @Value("${brickz.security.login-rate-limit.window-seconds:300}") long windowSeconds
    ) {
        this.redisCacheService = redisCacheService;
        this.accountRepository = accountRepository;
        this.maxFailures = Math.max(1, maxFailures);
        this.windowSeconds = Math.max(1L, windowSeconds);
    }

    /**
     * Returns {@code true} if the principal is currently blocked — either by an
     * active lockout timeout in Redis or because they have exceeded
     * {@code maxFailures} within the sliding window.
     */
    public boolean isBlocked(String principal) {
        String lockoutKey = lockoutKey(principal);
        if (redisCacheService.exists(lockoutKey)) {
            return true;
        }

        String attemptsKey = attemptsKey(principal);
        String value = redisCacheService.get(attemptsKey);
        if (value == null) {
            return false;
        }
        try {
            return Long.parseLong(value) >= maxFailures;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Returns the remaining lockout duration in seconds, or {@code -1} if
     * the principal is not in an active lockout timeout.
     */
    public long getLockoutRemainingSeconds(String principal) {
        String lockoutKey = lockoutKey(principal);
        Long ttl = redisCacheService.getExpire(lockoutKey, TimeUnit.SECONDS);
        return (ttl != null && ttl > 0) ? ttl : -1;
    }

    /**
     * Records a failed login attempt. When the failure count reaches
     * {@code maxFailures}, a lockout is triggered at the current tier.
     * <p>
     * If the tier exceeds the maximum progressive tier, the account is
     * permanently locked in the database.
     */
    @Transactional
    public void recordFailure(String principal) {
        String attemptsKey = attemptsKey(principal);
        Long current = redisCacheService.executeScript(
                RECORD_FAILURE_SCRIPT,
                List.of(attemptsKey),
                Long.toString(windowSeconds)
        );

        if (current != null && current >= maxFailures) {
            triggerLockout(principal);
        }
    }

    /**
     * Records a successful login. Clears the failure counter and resets
     * the lockout tier so the user starts fresh.
     */
    public void recordSuccess(String principal) {
        String normalized = normalize(principal);
        redisCacheService.deleteAll(List.of(
                RedisKeyPrefix.LOGIN_ATTEMPTS + normalized,
                RedisKeyPrefix.LOGIN_LOCKOUT + normalized,
                RedisKeyPrefix.LOGIN_LOCKOUT_TIER + normalized
        ));
    }

    private void triggerLockout(String principal) {
        String normalized = normalize(principal);
        int tier = currentTier(normalized);

        if (tier >= LOCKOUT_DURATIONS_SECONDS.length) {
            lockAccountPermanently(normalized);
            return;
        }

        long lockoutDuration = LOCKOUT_DURATIONS_SECONDS[tier];

        // Set the lockout key with the appropriate TTL
        redisCacheService.putWithTtl(
                RedisKeyPrefix.LOGIN_LOCKOUT + normalized,
                String.valueOf(tier),
                lockoutDuration,
                TimeUnit.SECONDS
        );

        // Advance the tier for the next lockout
        redisCacheService.putWithTtl(
                RedisKeyPrefix.LOGIN_LOCKOUT_TIER + normalized,
                String.valueOf(tier + 1),
                TIER_RETENTION_SECONDS,
                TimeUnit.SECONDS
        );

        // Clear the attempts counter so it doesn't immediately re-trigger on expiry
        redisCacheService.delete(RedisKeyPrefix.LOGIN_ATTEMPTS + normalized);

        log.warn("Account [{}] locked out at tier {} for {} seconds", normalized, tier, lockoutDuration);
    }

    private int currentTier(String normalized) {
        String tierKey = RedisKeyPrefix.LOGIN_LOCKOUT_TIER + normalized;
        String value = redisCacheService.get(tierKey);
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void lockAccountPermanently(String normalized) {
        int updated = accountRepository.lockByUsername(normalized, OffsetDateTime.now());
        if (updated > 0) {
            log.error("Account [{}] has been permanently locked due to repeated failed login attempts", normalized);
        } else {
            log.warn("Attempted to permanently lock account [{}] but no matching account was found", normalized);
        }

        // Clean up Redis state — the database lock is now the source of truth
        redisCacheService.deleteAll(List.of(
                RedisKeyPrefix.LOGIN_ATTEMPTS + normalized,
                RedisKeyPrefix.LOGIN_LOCKOUT + normalized,
                RedisKeyPrefix.LOGIN_LOCKOUT_TIER + normalized
        ));
    }

    private String attemptsKey(String principal) {
        return RedisKeyPrefix.LOGIN_ATTEMPTS + normalize(principal);
    }

    private String lockoutKey(String principal) {
        return RedisKeyPrefix.LOGIN_LOCKOUT + normalize(principal);
    }

    private String normalize(String principal) {
        if (principal == null) {
            return "";
        }
        return principal.trim().toLowerCase(Locale.ROOT);
    }
}

