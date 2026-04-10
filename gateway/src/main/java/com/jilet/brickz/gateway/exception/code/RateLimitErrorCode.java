package com.jilet.brickz.gateway.exception.code;

import com.jilet.brickz.exception.api.BrickzErrorCode;
import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.gateway.exception.type.GatewayErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum RateLimitErrorCode implements BrickzErrorCode {
    TOO_MANY_LOGIN_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "Too many concurrent login attempts. Please try again shortly."),
    TOO_MANY_REGISTRATION_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "Too many registration attempts. Please try again later."),
    TOO_MANY_REFRESH_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "Too many token refresh attempts. Please try again later.");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    @Override
    public BrickzErrorType getType() {
        return GatewayErrorType.RATE_LIMIT_ERROR;
    }
}

