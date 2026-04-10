package com.jilet.brickz.gateway.exception.handler.internal;

import com.jilet.brickz.gateway.exception.code.AccountAccessibilityErrorCode;
import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.gateway.exception.type.GatewayErrorType;
import com.jilet.brickz.exception.api.BrickzExceptionAPI;
import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import com.jilet.brickz.exception.api.InternalErrorHandler;
import lombok.NoArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Log4j2
@Component
@NoArgsConstructor
public class GatewayAccountAccessibilityErrorHandler implements InternalErrorHandler<AccountAccessibilityErrorCode> {
    @Override
    public BrickzErrorType getHandledErrorType() {
        return GatewayErrorType.ACCOUNT_ACCESSIBILITY_ERROR;
    }

    @Override
    public Class<AccountAccessibilityErrorCode> getHandledErrorCodeClass() {
        return AccountAccessibilityErrorCode.class;
    }

    @Override
    public ResponseEntity<ErrorResponseDTO> handleTypedError(BrickzExceptionAPI ex, AccountAccessibilityErrorCode errorCode) {
        log.error("Account accessibility error occurred", ex);
        String message = switch (errorCode) {
            case ACCOUNT_TEMPORARILY_LOCKED -> ex.getMessage();
            case BAD_CREDENTIALS,
                    AUTHENTICATION_REQUIRED,
                    ACCESS_DENIED,
                    CSRF_TOKEN_INVALID,
                    TOO_MANY_LOGIN_ATTEMPTS,
                    ACCOUNT_NOT_ENABLED,
                    ACCOUNT_EXPIRED,
                    ACCOUNT_LOCKED -> errorCode.getDefaultMessage();
        };
        ErrorResponseDTO dto = new ErrorResponseDTO(errorCode, message);
        return ResponseEntity.status(errorCode.getHttpStatus()).body(dto);
    }
}
