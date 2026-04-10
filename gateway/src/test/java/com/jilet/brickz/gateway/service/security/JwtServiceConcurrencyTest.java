package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.dto.security.TokenPairDTO;
import com.jilet.brickz.gateway.entity.security.AccountEntity;
import com.jilet.brickz.gateway.repository.security.AccountRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtServiceConcurrencyTest {

    private static final String TEST_KEY = "BFt1cc5Gnn3GHbkAfOR6YYmRlVUC+QnSmWKWCcR4KBhSwP4w9oCx6L26bB5GRvpjvYfGEJ2OmAvcuOwuBS1Nsg==";

    @Test
    void refreshTokenRotationAllowsOnlyOneConcurrentRefresh() throws Exception {
        JwtTokenStateService tokenStateService = mock(JwtTokenStateService.class);
        AccountRepository accountRepository = mock(AccountRepository.class);
        when(tokenStateService.isBlacklisted(anyString())).thenReturn(false);
        when(tokenStateService.isFamilyInvalidated(anyString())).thenReturn(false);

        AccountEntity account = new AccountEntity();
        account.setUsername("alice");
        account.setEnabled(true);
        account.setExpired(false);
        account.setLocked(false);
        when(accountRepository.findNonDeletedByUsernameWithRolesAndAuthorities("alice")).thenReturn(Optional.of(account));

        AtomicBoolean rotationConsumed = new AtomicBoolean(false);
        when(tokenStateService.rotateRefreshToken(anyString(), anyString(), anyString(), any(Instant.class), any(Instant.class)))
                .thenAnswer(invocation -> rotationConsumed.compareAndSet(false, true));

        JwtService jwtService = new JwtService(
                tokenStateService,
                accountRepository,
                "kid-2026-03",
                "kid-2026-03:" + TEST_KEY,
                900_000L,
                1_209_600_000L,
                "gateway-service",
                "brickz-api",
                "None",
                true,
                60_000L
        );

        TokenPairDTO pair = jwtService.issueTokenPair("alice");
        String tokenFamily = jwtService.extractTokenFamily(pair.refreshToken());

        try (ExecutorService executorService = Executors.newFixedThreadPool(2)) {
            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            Callable<Boolean> refreshTask = () -> {
                ready.countDown();
                if (!start.await(2, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Test synchronization failed");
                }

                try {
                    jwtService.refreshTokenPair(pair.refreshToken());
                    return true;
                } catch (BrickzRuntimeException ex) {
                    return false;
                }
            };

            List<Future<Boolean>> futures = new ArrayList<>();
            futures.add(executorService.submit(refreshTask));
            futures.add(executorService.submit(refreshTask));

            assertTrue(ready.await(2, TimeUnit.SECONDS));
            start.countDown();

            int successes = 0;
            int failures = 0;
            for (Future<Boolean> future : futures) {
                if (future.get(3, TimeUnit.SECONDS)) {
                    successes++;
                } else {
                    failures++;
                }
            }

            assertEquals(1, successes, "Exactly one refresh request should succeed");
            assertEquals(1, failures, "Exactly one refresh request should fail as replay");
        }

        verify(tokenStateService, times(2))
                .rotateRefreshToken(eq(tokenFamily), anyString(), anyString(), any(Instant.class), any(Instant.class));
        verify(tokenStateService, atLeastOnce()).invalidateFamily(eq(tokenFamily), any(Instant.class));
    }
}


