package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.imcache.service.RedisCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RequestRateLimitServiceTest {

    @Mock
    private RedisCacheService redisCacheService;

    private RequestRateLimitService requestRateLimitService;

    @BeforeEach
    void setUp() {
        requestRateLimitService = new RequestRateLimitService(redisCacheService);
    }

    @Test
    void isRateLimited_returnsTrueWhenCurrentCountExceedsLimit() {
        when(redisCacheService.executeScript(any(DefaultRedisScript.class), eq(List.of("rate:refresh:127.0.0.1")), eq("60"))).thenReturn(6L);

        boolean limited = requestRateLimitService.isRateLimited("refresh", "127.0.0.1", 5, 60);

        assertTrue(limited);
    }

    @Test
    void isRateLimited_returnsFalseWhenCurrentCountEqualsLimit() {
        when(redisCacheService.executeScript(any(DefaultRedisScript.class), eq(List.of("rate:refresh:127.0.0.1")), eq("60"))).thenReturn(5L);

        boolean limited = requestRateLimitService.isRateLimited("refresh", "127.0.0.1", 5, 60);

        assertFalse(limited);
    }

    @Test
    void isRateLimited_returnsFalseWhenRedisReturnsNull() {
        when(redisCacheService.executeScript(any(DefaultRedisScript.class), eq(List.of("rate:register:unknown")), eq("60"))).thenReturn(null);

        boolean limited = requestRateLimitService.isRateLimited("register", null, 5, 60);

        assertFalse(limited);
    }

    @Test
    void isRateLimited_clampsWindowSecondsToOne() {
        when(redisCacheService.executeScript(any(DefaultRedisScript.class), eq(List.of("rate:refresh:127.0.0.1")), eq("1"))).thenReturn(1L);

        requestRateLimitService.isRateLimited("refresh", "127.0.0.1", 5, 0);

        verify(redisCacheService).executeScript(any(DefaultRedisScript.class), eq(List.of("rate:refresh:127.0.0.1")), eq("1"));
    }
}

