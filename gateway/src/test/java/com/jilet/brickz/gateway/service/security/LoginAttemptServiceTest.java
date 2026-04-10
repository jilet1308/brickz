package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.imcache.service.RedisCacheService;
import com.jilet.brickz.gateway.repository.security.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginAttemptServiceTest {

    @Mock
    private RedisCacheService redisCacheService;
    @Mock
    private AccountRepository accountRepository;

    private LoginAttemptService loginAttemptService;

    @BeforeEach
    void setUp() {
        loginAttemptService = new LoginAttemptService(redisCacheService, accountRepository, 5, 300);
    }

    @Test
    void isBlocked_returnsTrueWhenLockoutExists() {
        when(redisCacheService.exists("login:lockout:alice")).thenReturn(true);

        boolean blocked = loginAttemptService.isBlocked("Alice");

        assertTrue(blocked);
        verify(redisCacheService, never()).get(any());
    }

    @Test
    void isBlocked_returnsFalseWhenNoLockoutAndNoAttempts() {
        when(redisCacheService.exists("login:lockout:alice")).thenReturn(false);
        when(redisCacheService.get("login:attempts:alice")).thenReturn(null);

        boolean blocked = loginAttemptService.isBlocked(" Alice ");

        assertFalse(blocked);
    }

    @Test
    void isBlocked_returnsTrueWhenAttemptsReachThreshold() {
        when(redisCacheService.exists("login:lockout:alice")).thenReturn(false);
        when(redisCacheService.get("login:attempts:alice")).thenReturn("5");

        boolean blocked = loginAttemptService.isBlocked("ALICE");

        assertTrue(blocked);
    }

    @Test
    void isBlocked_returnsFalseWhenAttemptsAreMalformed() {
        when(redisCacheService.exists("login:lockout:alice")).thenReturn(false);
        when(redisCacheService.get("login:attempts:alice")).thenReturn("oops");

        boolean blocked = loginAttemptService.isBlocked("alice");

        assertFalse(blocked);
    }

    @Test
    void getLockoutRemainingSeconds_returnsTtlWhenPositive() {
        when(redisCacheService.getExpire("login:lockout:alice", TimeUnit.SECONDS)).thenReturn(42L);

        long remaining = loginAttemptService.getLockoutRemainingSeconds("alice");

        assertEquals(42L, remaining);
    }

    @Test
    void getLockoutRemainingSeconds_returnsMinusOneWhenNoActiveLockout() {
        when(redisCacheService.getExpire("login:lockout:alice", TimeUnit.SECONDS)).thenReturn(0L);

        long remaining = loginAttemptService.getLockoutRemainingSeconds("alice");

        assertEquals(-1L, remaining);
    }

    @Test
    void recordFailure_triggersProgressiveLockoutAtCurrentTier() {
        when(redisCacheService.executeScript(any(DefaultRedisScript.class), eq(List.of("login:attempts:alice")), eq("300"))).thenReturn(5L);
        when(redisCacheService.get("login:lockout-tier:alice")).thenReturn("1");

        loginAttemptService.recordFailure(" Alice ");

        verify(redisCacheService).putWithTtl("login:lockout:alice", "1", 600L, TimeUnit.SECONDS);
        verify(redisCacheService).putWithTtl("login:lockout-tier:alice", "2", 90000L, TimeUnit.SECONDS);
        verify(redisCacheService).delete("login:attempts:alice");
        verify(accountRepository, never()).lockByUsername(any(), any(OffsetDateTime.class));
    }

    @Test
    void recordFailure_permanentlyLocksWhenTierIsExhausted() {
        when(redisCacheService.executeScript(any(DefaultRedisScript.class), eq(List.of("login:attempts:alice")), eq("300"))).thenReturn(5L);
        when(redisCacheService.get("login:lockout-tier:alice")).thenReturn("5");
        when(accountRepository.lockByUsername(eq("alice"), any(OffsetDateTime.class))).thenReturn(1);

        loginAttemptService.recordFailure("ALICE");

        verify(accountRepository).lockByUsername(eq("alice"), any(OffsetDateTime.class));
        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisCacheService).deleteAll(keysCaptor.capture());
        assertEquals(List.of("login:attempts:alice", "login:lockout:alice", "login:lockout-tier:alice"), keysCaptor.getValue());
    }

    @Test
    void recordSuccess_clearsAttemptLockoutAndTierKeys() {
        loginAttemptService.recordSuccess(" Alice ");

        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisCacheService).deleteAll(keysCaptor.capture());
        assertEquals(List.of("login:attempts:alice", "login:lockout:alice", "login:lockout-tier:alice"), keysCaptor.getValue());
    }
}
