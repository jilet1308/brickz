package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.exception.code.AccountAccessibilityErrorCode;
import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.exception.code.JwtErrorCode;
import com.jilet.brickz.gateway.dto.security.AccountCreateDTO;
import com.jilet.brickz.gateway.dto.security.LoginRequestDTO;
import com.jilet.brickz.gateway.dto.security.TokenPairDTO;
import com.jilet.brickz.gateway.entity.security.AccountEntity;
import com.jilet.brickz.gateway.enumeration.security.BrickzStandardRole;
import com.jilet.brickz.gateway.repository.security.AccountRepository;
import com.jilet.brickz.gateway.component.security.validator.AccountValidator;
import com.jilet.brickz.imcache.service.RedisCacheService;
import com.jilet.brickz.gateway.service.mail.GatewayMailService;
import com.jilet.brickz.mail.api.dto.MailTemplateDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.jspecify.annotations.NonNull;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;

@Log4j2
@Service
@RequiredArgsConstructor
@Lazy(false)
public class AccountService implements UserDetailsService {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ACCOUNT_ACTIVATION_PREFIX = "acc-activation";
    private static final String ACTIVATION_CODE_SEPARATOR = ":";
    private static final Duration ACCOUNT_ACTIVATION_TTL = Duration.ofHours(24);

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleRegistry roleRegistry;
    private final AccountValidator accountValidator;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;
    private final GatewayMailService gatewayMailService;
    private final RedisCacheService redisCacheService;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(@NonNull String username) {
        var account = accountRepository.findNonDeletedByUsernameWithRolesAndAuthorities(username)
                .orElseThrow(() -> new UsernameNotFoundException(username));

        ensureAccountIsAccessible(account);
        return account;
    }

    @Transactional
    public void createStandardAccount(AccountCreateDTO dto){
        accountValidator.validateAccountCreateRequest(dto);

        AccountEntity entity = new AccountEntity();
        entity.setUsername(dto.username());
        entity.setPassword(passwordEncoder.encode(dto.password()));
        entity.setNickname(dto.nickname());
        entity.setMailAddress(dto.mailAddress());
        entity.setPhoneNumber(dto.phoneNumber());
        entity.setExpired(false);
        entity.setLocked(false);
        entity.setEnabled(false);
        entity.setDeleted(false);
        entity.setRoles(Set.of(roleRegistry.get(BrickzStandardRole.STANDARD_USER)));

//        generateAndSendActivationMail(accountRepository.save(entity));
    }

    @Transactional(readOnly = true)
    @ConcurrencyLimit(limitString = "${brickz.security.login-rate-limit.max-concurrent-attempts:5}", policy = ConcurrencyLimit.ThrottlePolicy.REJECT)
    public TokenPairDTO loginAccount(LoginRequestDTO dto){
        if (dto == null) {
            throw new BrickzRuntimeException(AccountAccessibilityErrorCode.BAD_CREDENTIALS, "Bad credentials");
        }
        accountValidator.validateLoginRequest(dto);
        String principal = dto.username();
        if (loginAttemptService.isBlocked(principal)) {
            long remainingSeconds = loginAttemptService.getLockoutRemainingSeconds(principal);
            if (remainingSeconds > 0) {
                throw new BrickzRuntimeException(
                        AccountAccessibilityErrorCode.ACCOUNT_TEMPORARILY_LOCKED,
                        "Account is temporarily locked. Try again in " + remainingSeconds + " seconds"
                );
            }
            throw new BrickzRuntimeException(
                    AccountAccessibilityErrorCode.TOO_MANY_LOGIN_ATTEMPTS,
                    "Too many failed login attempts"
            );
        }

        try {
            AccountEntity accountEntity = accountRepository.findNonDeletedByUsernameWithRolesAndAuthorities(dto.username())
                            .orElseThrow(() -> new BrickzRuntimeException(AccountAccessibilityErrorCode.BAD_CREDENTIALS, "Bad credentials"));

            if (!passwordEncoder.matches(dto.password(), accountEntity.getPassword())) {
                throw new BrickzRuntimeException(AccountAccessibilityErrorCode.BAD_CREDENTIALS, "Bad credentials");
            }

            ensureAccountIsAccessible(accountEntity);
            loginAttemptService.recordSuccess(principal);
            return jwtService.issueTokenPair(dto.username());
        } catch (BrickzRuntimeException ex) {
            if (ex.getErrorCode() == AccountAccessibilityErrorCode.BAD_CREDENTIALS) {
                loginAttemptService.recordFailure(principal);
            }
            throw ex;
        }
    }

    private void ensureAccountIsAccessible(AccountEntity account) {
        if (Boolean.FALSE.equals(account.getEnabled())) {
            throw new BrickzRuntimeException(AccountAccessibilityErrorCode.ACCOUNT_NOT_ENABLED, "Account is not enabled.");
        }

        if (Boolean.TRUE.equals(account.getExpired())) {
            throw new BrickzRuntimeException(AccountAccessibilityErrorCode.ACCOUNT_EXPIRED, "Account is expired.");
        }

        if (Boolean.TRUE.equals(account.getLocked())) {
            throw new BrickzRuntimeException(AccountAccessibilityErrorCode.ACCOUNT_LOCKED, "Account is locked.");
        }
    }
    
    public void logout(String authorizationHeader, String refreshToken){
        try {
            // token is short-lived, so a failure here is logged but does not block logout.
            if (authorizationHeader != null && authorizationHeader.startsWith(BEARER_PREFIX)) {
                String accessToken = authorizationHeader.substring(BEARER_PREFIX.length());
                if (!accessToken.isBlank()) {
                    try {
                        jwtService.invalidateToken(accessToken);
                    } catch (RuntimeException ex) {
                        log.warn("Access token invalidation failed during logout (best-effort): ", ex);
                    }
                }
            }

            // Refresh token invalidation is critical: the token is long-lived and
            // can be used to generate new access tokens. If this fails, the client must
            // know so it can retry — otherwise the token family stays valid.
            if (refreshToken != null && !refreshToken.isBlank()) {
                try {
                    jwtService.invalidateToken(refreshToken);
                } catch (RuntimeException ex) {
                    log.error("Refresh token invalidation failed during logout — tokens may still be usable: ", ex);
                    throw new BrickzRuntimeException(
                            JwtErrorCode.TOKEN_INVALIDATION_FAILED,
                            "Logout could not revoke refresh token. Please try again."
                    );
                }
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    public void activateAccount(String activationCode){
    }


    private String generateAccountActivationCode(String accountId){
        String encodedAccountId = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(accountId.getBytes(StandardCharsets.UTF_8));

        String activationUuid = UUID.randomUUID().toString();
        String activationCode = ACCOUNT_ACTIVATION_PREFIX
                + ACTIVATION_CODE_SEPARATOR
                + activationUuid
                + ACTIVATION_CODE_SEPARATOR
                + encodedAccountId;

        persistActivationCode(activationCode);

        return ACCOUNT_ACTIVATION_PREFIX + ACTIVATION_CODE_SEPARATOR + activationUuid;
    }

    private void persistActivationCode(String activationCode){
        String[] parts = activationCode.split(ACTIVATION_CODE_SEPARATOR, 3);
        String activationUrlSuffix = parts[0] + ACTIVATION_CODE_SEPARATOR + parts[1];
        redisCacheService.putWithTtl(activationUrlSuffix, activationCode, ACCOUNT_ACTIVATION_TTL);
    }

//    private void generateAndSendActivationMail(AccountEntity account){
////        String activationCode = generateAccountActivationCode(account.getId());
////
////        MailTemplateDTO dto = new MailTemplateDTO(
////
////        );
//
////        gatewayMailService.sendTemplated(dto);
//    }

//TODO: Reset password flow
//    @Transactional
//    public void resetPassword(PasswordResetRequestDTO dto){
//        if (dto == null || dto.username() == null || dto.username().isBlank()) {
//            throw new UsernameNotFoundException("Bad credentials");
//        }
//
//        accountValidator.validatePasswordUpdate(dto.newPassword());
//
//        AccountEntity account = accountRepository.findByUsernameAndDeletedFalse(dto.username())
//                .orElseThrow(() -> new UsernameNotFoundException(dto.username()));
//
//        account.setPassword(passwordEncoder.encode(dto.newPassword()));
//        accountRepository.save(account);
//    }
}
