package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.imcache.service.RedisCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtTokenStateServiceTest {

    @Mock
    private RedisCacheService redisCacheService;

    private JwtTokenStateService jwtTokenStateService;

    @BeforeEach
    void setUp() {
        jwtTokenStateService = new JwtTokenStateService(redisCacheService);
    }

    @Test
    void blacklist_setsRedisKeyWhenExpiryIsInFuture() {
        jwtTokenStateService.blacklist("token-1", Instant.now().plusSeconds(60));

        ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
        verify(redisCacheService).putWithTtl(eq("jwt:blacklist:token-1"), eq("1"), ttlCaptor.capture());
        assertTrue(ttlCaptor.getValue().toMillis() > 0);
    }

    @Test
    void blacklist_skipsRedisWriteWhenExpiryIsInPast() {
        jwtTokenStateService.blacklist("token-1", Instant.now().minusSeconds(1));

        verify(redisCacheService, org.mockito.Mockito.never()).putWithTtl(eq("jwt:blacklist:token-1"), eq("1"), any(Duration.class));
    }

    @Test
    void isBlacklisted_returnsTrueWhenRedisContainsKey() {
        when(redisCacheService.exists("jwt:blacklist:token-1")).thenReturn(true);

        boolean blacklisted = jwtTokenStateService.isBlacklisted("token-1");

        assertTrue(blacklisted);
    }

    @Test
    void registerRefreshTokenFamily_setsActiveRefreshKeyWithTtl() {
        jwtTokenStateService.registerRefreshTokenFamily("family-1", "refresh-1", Instant.now().plusSeconds(120));

        verify(redisCacheService).putWithTtl(eq("jwt:family:active-refresh:family-1"), eq("refresh-1"), any(Duration.class));
    }

    @Test
    void isRefreshTokenUsable_returnsFalseWhenFamilyIsInvalidated() {
        when(redisCacheService.exists("jwt:family:invalidated:family-1")).thenReturn(true);

        boolean usable = jwtTokenStateService.isRefreshTokenUsable("family-1", "refresh-1");

        assertFalse(usable);
        verify(redisCacheService, org.mockito.Mockito.never()).get(any());
    }

    @Test
    void isRefreshTokenUsable_returnsTrueWhenFamilyActiveTokenMatches() {
        when(redisCacheService.exists("jwt:family:invalidated:family-1")).thenReturn(false);
        when(redisCacheService.get("jwt:family:active-refresh:family-1")).thenReturn("refresh-1");

        boolean usable = jwtTokenStateService.isRefreshTokenUsable("family-1", "refresh-1");

        assertTrue(usable);
    }

    @Test
    void rotateRefreshToken_returnsFalseWhenNextFamilyIsExpired() {
        boolean rotated = jwtTokenStateService.rotateRefreshToken(
                "family-1",
                "refresh-1",
                "refresh-2",
                Instant.now().minusSeconds(1),
                Instant.now().plusSeconds(60)
        );

        assertFalse(rotated);
        verify(redisCacheService, org.mockito.Mockito.never()).executeScript(any(DefaultRedisScript.class), any(List.class), any());
    }

    @Test
    void rotateRefreshToken_returnsTrueWhenScriptReturnsOne() {
        when(redisCacheService.executeScript(any(DefaultRedisScript.class), eq(List.of("jwt:family:invalidated:family-1", "jwt:family:active-refresh:family-1", "jwt:blacklist:refresh-1")), any(), any(), any(), any(), any()))
                .thenReturn(1L);

        boolean rotated = jwtTokenStateService.rotateRefreshToken(
                "family-1",
                "refresh-1",
                "refresh-2",
                Instant.now().plusSeconds(120),
                Instant.now().plusSeconds(30)
        );

        assertTrue(rotated);
    }

    @Test
    void invalidateFamily_marksInvalidatedAndDeletesActiveRefreshKey() {
        jwtTokenStateService.invalidateFamily("family-1", Instant.now().plusSeconds(60));

        verify(redisCacheService).putWithTtl(eq("jwt:family:invalidated:family-1"), eq("1"), any(Duration.class));
        verify(redisCacheService).delete("jwt:family:active-refresh:family-1");
    }
}
