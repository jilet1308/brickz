package com.jilet.brickz.gateway.exception.code;

import com.jilet.brickz.exception.api.BrickzErrorCode;
import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.gateway.exception.type.GatewayErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum JwtErrorCode implements BrickzErrorCode {
    INVALID_ACCESS_TOKEN(HttpStatus.UNAUTHORIZED, "Invalid credentials"),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Login required"),
    TOKEN_INVALIDATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Logout could not revoke refresh token. Please try again.");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    @Override
    public BrickzErrorType getType() {
        return GatewayErrorType.JWT_ERROR;
    }
}

