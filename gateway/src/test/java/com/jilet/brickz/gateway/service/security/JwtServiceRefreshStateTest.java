package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.exception.code.AccountAccessibilityErrorCode;
import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.dto.security.TokenPairDTO;
import com.jilet.brickz.gateway.entity.security.AccountEntity;
import com.jilet.brickz.gateway.repository.security.AccountRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtServiceRefreshStateTest {

    private static final String TEST_KEY = "BFt1cc5Gnn3GHbkAfOR6YYmRlVUC+QnSmWKWCcR4KBhSwP4w9oCx6L26bB5GRvpjvYfGEJ2OmAvcuOwuBS1Nsg==";

    @Test
    void refreshTokenPair_shouldRejectLockedAccount() {
        JwtTokenStateService tokenStateService = mock(JwtTokenStateService.class);
        AccountRepository accountRepository = mock(AccountRepository.class);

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

        AccountEntity lockedAccount = new AccountEntity();
        lockedAccount.setUsername("alice");
        lockedAccount.setEnabled(true);
        lockedAccount.setExpired(false);
        lockedAccount.setLocked(true);

        when(accountRepository.findNonDeletedByUsernameWithRolesAndAuthorities("alice")).thenReturn(Optional.of(lockedAccount));

        BrickzRuntimeException ex = assertThrows(BrickzRuntimeException.class, () -> jwtService.refreshTokenPair(pair.refreshToken()));

        assertEquals(AccountAccessibilityErrorCode.ACCOUNT_LOCKED, ex.getErrorCode());
        verify(tokenStateService, never()).rotateRefreshToken(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
    }
}

