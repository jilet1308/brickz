package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.exception.code.AccountAccessibilityErrorCode;
import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.component.security.validator.AccountValidator;
import com.jilet.brickz.gateway.dto.security.LoginRequestDTO;
import com.jilet.brickz.gateway.dto.security.TokenPairDTO;
import com.jilet.brickz.gateway.entity.security.AccountEntity;
import com.jilet.brickz.gateway.repository.security.AccountRepository;
import com.jilet.brickz.gateway.service.mail.GatewayMailService;
import com.jilet.brickz.imcache.service.RedisCacheService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountServiceLoginStateTest {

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
        mocks.close();
    }

    @Test
    void loginAccount_shouldRejectDisabledAccountBeforeIssuingTokens() {
        LoginRequestDTO request = new LoginRequestDTO("jilet", "pw");
        AccountEntity account = validAccount();
        account.setEnabled(false);

        when(accountRepository.findNonDeletedByUsernameWithRolesAndAuthorities("jilet")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("pw", "encoded")).thenReturn(true);

        BrickzRuntimeException ex = assertThrows(BrickzRuntimeException.class, () -> accountService.loginAccount(request));

        assertEquals(AccountAccessibilityErrorCode.ACCOUNT_NOT_ENABLED, ex.getErrorCode());
        verify(jwtService, never()).issueTokenPair("jilet");
    }

    @Test
    void loginAccount_shouldRejectExpiredAccountBeforeIssuingTokens() {
        LoginRequestDTO request = new LoginRequestDTO("jilet", "pw");
        AccountEntity account = validAccount();
        account.setExpired(true);

        when(accountRepository.findNonDeletedByUsernameWithRolesAndAuthorities("jilet")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("pw", "encoded")).thenReturn(true);

        BrickzRuntimeException ex = assertThrows(BrickzRuntimeException.class, () -> accountService.loginAccount(request));

        assertEquals(AccountAccessibilityErrorCode.ACCOUNT_EXPIRED, ex.getErrorCode());
        verify(jwtService, never()).issueTokenPair("jilet");
    }

    @Test
    void loginAccount_shouldRejectLockedAccountBeforeIssuingTokens() {
        LoginRequestDTO request = new LoginRequestDTO("jilet", "pw");
        AccountEntity account = validAccount();
        account.setLocked(true);

        when(accountRepository.findNonDeletedByUsernameWithRolesAndAuthorities("jilet")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("pw", "encoded")).thenReturn(true);

        BrickzRuntimeException ex = assertThrows(BrickzRuntimeException.class, () -> accountService.loginAccount(request));

        assertEquals(AccountAccessibilityErrorCode.ACCOUNT_LOCKED, ex.getErrorCode());
        verify(jwtService, never()).issueTokenPair("jilet");
    }

    @Test
    void loginAccount_shouldIssueTokensForAccessibleAccount() {
        LoginRequestDTO request = new LoginRequestDTO("jilet", "pw");
        AccountEntity account = validAccount();
        TokenPairDTO tokenPair = new TokenPairDTO("access", "refresh");

        when(accountRepository.findNonDeletedByUsernameWithRolesAndAuthorities("jilet")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("pw", "encoded")).thenReturn(true);
        when(jwtService.issueTokenPair("jilet")).thenReturn(tokenPair);

        TokenPairDTO result = accountService.loginAccount(request);

        assertEquals(tokenPair, result);
        verify(jwtService).issueTokenPair("jilet");
    }

    @Test
    void loginAccount_shouldRejectWhenPerUsernameFailureLimitIsExceeded() {
        LoginRequestDTO request = new LoginRequestDTO("jilet", "pw");
        when(loginAttemptService.isBlocked("jilet")).thenReturn(true);

        BrickzRuntimeException ex = assertThrows(BrickzRuntimeException.class, () -> accountService.loginAccount(request));

        assertEquals(AccountAccessibilityErrorCode.TOO_MANY_LOGIN_ATTEMPTS, ex.getErrorCode());
        verifyNoInteractions(accountRepository);
        verifyNoInteractions(jwtService);
    }

    @Test
    void loginAccount_shouldRejectWithTemporaryLockWhenLockoutTimeoutIsActive() {
        LoginRequestDTO request = new LoginRequestDTO("jilet", "pw");
        when(loginAttemptService.isBlocked("jilet")).thenReturn(true);
        when(loginAttemptService.getLockoutRemainingSeconds("jilet")).thenReturn(180L);

        BrickzRuntimeException ex = assertThrows(BrickzRuntimeException.class, () -> accountService.loginAccount(request));

        assertEquals(AccountAccessibilityErrorCode.ACCOUNT_TEMPORARILY_LOCKED, ex.getErrorCode());
        verifyNoInteractions(accountRepository);
        verifyNoInteractions(jwtService);
    }


    private AccountEntity validAccount() {
        AccountEntity account = new AccountEntity();
        account.setUsername("jilet");
        account.setPassword("encoded");
        account.setEnabled(true);
        account.setExpired(false);
        account.setLocked(false);
        return account;
    }
}

