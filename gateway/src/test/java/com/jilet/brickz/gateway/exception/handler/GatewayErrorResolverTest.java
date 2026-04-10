package com.jilet.brickz.gateway.exception.handler;

import com.jilet.brickz.gateway.exception.code.AccountCreationErrorCode;
import com.jilet.brickz.gateway.exception.code.RateLimitErrorCode;
import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import com.jilet.brickz.gateway.exception.handler.external.UsernameNotFoundErrorHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.resilience.InvocationRejectedException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GatewayErrorResolverTest {

    private GatewayErrorResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new GatewayErrorResolver(
                new UsernameNotFoundErrorHandler(),
                new GatewayErrorHandlers(List.of())
        );
    }

    @Test
    void handleInvocationRejectedException_shouldMapLoginPathToLoginRateLimitCode() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getServletPath()).thenReturn("/api/auth/login");

        ResponseEntity<ErrorResponseDTO> response = resolver.handleInvocationRejectedException(
                mock(InvocationRejectedException.class),
                request
        );

        assertEquals(RateLimitErrorCode.TOO_MANY_LOGIN_ATTEMPTS, response.getBody().error());
        assertEquals(RateLimitErrorCode.TOO_MANY_LOGIN_ATTEMPTS.getDefaultMessage(), response.getBody().message());
        assertEquals(RateLimitErrorCode.TOO_MANY_LOGIN_ATTEMPTS.getHttpStatus(), response.getStatusCode());
    }

    @Test
    void handleInvocationRejectedException_shouldMapRefreshPathToRefreshRateLimitCode() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getServletPath()).thenReturn("/api/auth/refresh");

        ResponseEntity<ErrorResponseDTO> response = resolver.handleInvocationRejectedException(
                mock(InvocationRejectedException.class),
                request
        );

        assertEquals(RateLimitErrorCode.TOO_MANY_REFRESH_ATTEMPTS, response.getBody().error());
        assertEquals(RateLimitErrorCode.TOO_MANY_REFRESH_ATTEMPTS.getDefaultMessage(), response.getBody().message());
        assertEquals(RateLimitErrorCode.TOO_MANY_REFRESH_ATTEMPTS.getHttpStatus(), response.getStatusCode());
    }

    @Test
    void handleInvocationRejectedException_shouldFallbackForUnknownPath() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getServletPath()).thenReturn("/api/unknown");

        ResponseEntity<ErrorResponseDTO> response = resolver.handleInvocationRejectedException(
                mock(InvocationRejectedException.class),
                request
        );

        assertEquals(RateLimitErrorCode.TOO_MANY_LOGIN_ATTEMPTS, response.getBody().error());
        assertEquals("Too many requests. Please try again later.", response.getBody().message());
        assertEquals(RateLimitErrorCode.TOO_MANY_LOGIN_ATTEMPTS.getHttpStatus(), response.getStatusCode());
    }

    @Test
    void handleDataIntegrityViolationException_shouldMapRegistrationDuplicateConflict() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getServletPath()).thenReturn("/api/account/register");

        RuntimeException duplicateCause = new RuntimeException("duplicate key value violates unique constraint UK_T_ACCOUNT_USERNAME");
        DataIntegrityViolationException ex = new DataIntegrityViolationException("insert failed", duplicateCause);

        ResponseEntity<ErrorResponseDTO> response = resolver.handleDataIntegrityViolationException(ex, request);

        assertEquals(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, response.getBody().error());
        assertEquals("Registration field is unavailable.", response.getBody().message());
        assertEquals(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE.getHttpStatus(), response.getStatusCode());
    }

    @Test
    void handleDataIntegrityViolationException_shouldRethrowForNonRegistrationPath() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getServletPath()).thenReturn("/api/auth/login");

        DataIntegrityViolationException ex = new DataIntegrityViolationException("some constraint failure");

        assertThrows(DataIntegrityViolationException.class, () -> resolver.handleDataIntegrityViolationException(ex, request));
    }

    @Test
    void handleDataIntegrityViolationException_shouldRethrowNonDuplicateRegistrationViolation() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getServletPath()).thenReturn("/api/account/register");

        DataIntegrityViolationException ex = new DataIntegrityViolationException("not-null violation");

        assertThrows(DataIntegrityViolationException.class, () -> resolver.handleDataIntegrityViolationException(ex, request));
    }
}

