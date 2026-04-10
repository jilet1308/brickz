package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.exception.code.JwtErrorCode;
import com.jilet.brickz.gateway.component.security.validator.AccountValidator;
import com.jilet.brickz.gateway.service.mail.GatewayMailService;
import com.jilet.brickz.imcache.service.RedisCacheService;
import com.jilet.brickz.gateway.repository.security.AccountRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class AccountServiceLogoutTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private RoleRegistry roleRegistry;
    @Mock
    private AccountValidator accountValidator;
    @Mock
    private JwtService jwtService;
    @Mock
    private LoginAttemptService loginAttemptService;
    @Mock
    private GatewayMailService gatewayMailService;
    @Mock
    private RedisCacheService redisCacheService;

    private AutoCloseable mocks;
    private AccountService accountService;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        accountService = new AccountService(
                accountRepository,
                passwordEncoder,
                roleRegistry,
                accountValidator,
                jwtService,
                loginAttemptService,
                gatewayMailService,
                redisCacheService
        );
    }

    @AfterEach
    void tearDown() throws Exception {
        SecurityContextHolder.clearContext();
        mocks.close();
    }

    @Test
    void logout_shouldInvalidateAccessAndRefreshTokens() {
        accountService.logout("Bearer access-token", "refresh-token");

        verify(jwtService).invalidateToken("access-token");
        verify(jwtService).invalidateToken("refresh-token");
    }

    @Test
    void logout_shouldIgnoreMissingOrBlankTokens() {
        accountService.logout("Bearer   ", " ");

        verify(jwtService, never()).invalidateToken(ArgumentMatchers.anyString());
    }

    @Test
    void logout_shouldClearSecurityContextWhenTokensAreNull() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("user", "n/a"));

        accountService.logout(null, null);

        verifyNoInteractions(jwtService);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void logout_shouldClearSecurityContextEvenWhenAccessTokenInvalidationFails() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("user", "n/a"));

        doThrow(new RuntimeException("redis down")).when(jwtService).invalidateToken("access-token");

        accountService.logout("Bearer access-token", "refresh-token");

        verify(jwtService).invalidateToken("access-token");
        verify(jwtService).invalidateToken("refresh-token");
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void logout_shouldThrowWhenRefreshTokenInvalidationFails() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("user", "n/a"));

        doThrow(new RuntimeException("redis down")).when(jwtService).invalidateToken("refresh-token");

        BrickzRuntimeException ex = assertThrows(BrickzRuntimeException.class,
                () -> accountService.logout("Bearer access-token", "refresh-token"));

        assertEquals(JwtErrorCode.TOKEN_INVALIDATION_FAILED, ex.getErrorCode());
        verify(jwtService).invalidateToken("access-token");
        verify(jwtService).invalidateToken("refresh-token");
        // Security context should still be cleared even on failure (finally block)
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
