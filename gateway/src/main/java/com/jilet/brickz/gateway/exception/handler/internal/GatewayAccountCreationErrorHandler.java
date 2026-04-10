package com.jilet.brickz.gateway.exception.handler.internal;

import com.jilet.brickz.gateway.exception.code.AccountCreationErrorCode;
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
public class GatewayAccountCreationErrorHandler implements InternalErrorHandler<AccountCreationErrorCode> {

    @Override
    public BrickzErrorType getHandledErrorType() {
        return GatewayErrorType.ACCOUNT_CREATION_ERROR;
    }

    @Override
    public Class<AccountCreationErrorCode> getHandledErrorCodeClass() {
        return AccountCreationErrorCode.class;
    }

    @Override
    public ResponseEntity<ErrorResponseDTO> handleTypedError(BrickzExceptionAPI ex, AccountCreationErrorCode errorCode) {
        log.error("Account creation error occurred", ex);
        String message = switch (errorCode) {
            case REGISTRATION_FIELD_UNAVAILABLE,
                    PASSWORD_UNACCEPTABLE,
                    NICKNAME_UNACCEPTABLE,
                    PHONE_NUMBER_UNACCEPTABLE -> errorCode.getDefaultMessage();
        };
        ErrorResponseDTO dto = new ErrorResponseDTO(errorCode, message);
        return ResponseEntity.status(errorCode.getHttpStatus()).body(dto);
    }
}
