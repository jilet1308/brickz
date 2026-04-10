package com.jilet.brickz.gateway.exception.handler.internal;
import com.jilet.brickz.gateway.exception.code.RateLimitErrorCode;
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
public class GatewayRateLimitErrorHandler implements InternalErrorHandler<RateLimitErrorCode> {

    @Override
    public BrickzErrorType getHandledErrorType() {
        return GatewayErrorType.RATE_LIMIT_ERROR;
    }

    @Override
    public Class<RateLimitErrorCode> getHandledErrorCodeClass() {
        return RateLimitErrorCode.class;
    }

    @Override
    public ResponseEntity<ErrorResponseDTO> handleTypedError(BrickzExceptionAPI ex, RateLimitErrorCode errorCode) {
        log.warn("Rate limit error: ", ex);
        String message = switch (errorCode) {
            case TOO_MANY_LOGIN_ATTEMPTS,
                    TOO_MANY_REGISTRATION_ATTEMPTS,
                    TOO_MANY_REFRESH_ATTEMPTS -> errorCode.getDefaultMessage();
        };
        ErrorResponseDTO dto = new ErrorResponseDTO(errorCode, message);
        return ResponseEntity.status(errorCode.getHttpStatus()).body(dto);
    }
}

