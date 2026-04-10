package com.jilet.brickz.gateway.exception.handler.internal;

import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.gateway.exception.code.JwtErrorCode;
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
public class GatewayJwtErrorHandler implements InternalErrorHandler<JwtErrorCode> {

    @Override
    public BrickzErrorType getHandledErrorType() {
        return GatewayErrorType.JWT_ERROR;
    }

    @Override
    public Class<JwtErrorCode> getHandledErrorCodeClass() {
        return JwtErrorCode.class;
    }

    @Override
    public ResponseEntity<ErrorResponseDTO> handleTypedError(BrickzExceptionAPI ex, JwtErrorCode errorCode) {
        log.error("JWT error caught by the BrickzJwtErrorHandler: ", ex);
        String message = switch (errorCode) {
            case INVALID_ACCESS_TOKEN,
                    INVALID_REFRESH_TOKEN,
                    TOKEN_INVALIDATION_FAILED -> errorCode.getDefaultMessage();
        };
        return ResponseEntity.status(errorCode.getHttpStatus()).body(new ErrorResponseDTO(errorCode, message));
    }

}
