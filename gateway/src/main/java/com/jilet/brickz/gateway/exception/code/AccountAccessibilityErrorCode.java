package com.jilet.brickz.gateway.exception.code;

import com.jilet.brickz.exception.api.BrickzErrorCode;
import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.gateway.exception.type.GatewayErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AccountAccessibilityErrorCode implements BrickzErrorCode {
    BAD_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Bad credentials"),
    AUTHENTICATION_REQUIRED(HttpStatus.UNAUTHORIZED, "Authentication required"),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "Access denied"),
    CSRF_TOKEN_INVALID(HttpStatus.FORBIDDEN, "Invalid CSRF token"),
    TOO_MANY_LOGIN_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "Too many failed login attempts. Please try again later."),
    ACCOUNT_TEMPORARILY_LOCKED(HttpStatus.LOCKED, "Account is temporarily locked"),
    ACCOUNT_NOT_ENABLED(HttpStatus.FORBIDDEN, "Account activation action needed"),
    ACCOUNT_EXPIRED(HttpStatus.FORBIDDEN, "Bad credentials"),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "Account is locked");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    @Override
    public BrickzErrorType getType() {
        return GatewayErrorType.ACCOUNT_ACCESSIBILITY_ERROR;
    }
}

