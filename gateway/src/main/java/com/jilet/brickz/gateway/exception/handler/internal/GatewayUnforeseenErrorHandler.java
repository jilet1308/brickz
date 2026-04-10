package com.jilet.brickz.gateway.exception.handler.internal;

import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.exception.core.UnforeseenErrorCode;
import com.jilet.brickz.exception.core.UnforeseenErrorType;
import com.jilet.brickz.exception.api.BrickzExceptionAPI;
import com.jilet.brickz.exception.api.InternalErrorHandler;
import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import lombok.NoArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Log4j2
@Component
@NoArgsConstructor
public class GatewayUnforeseenErrorHandler implements InternalErrorHandler<UnforeseenErrorCode> {

    @Override
    public BrickzErrorType getHandledErrorType() {
        return UnforeseenErrorType.UNFORESEEN_ERROR;
    }

    @Override
    public Class<UnforeseenErrorCode> getHandledErrorCodeClass() {
        return UnforeseenErrorCode.class;
    }

    @Override
    public ResponseEntity<ErrorResponseDTO> handleTypedError(BrickzExceptionAPI ex, UnforeseenErrorCode errorCode) {
        log.error("Unforeseen error caught by the BrickzUnforeseenErrorHandler: ", ex);
        ErrorResponseDTO errorResponse = new ErrorResponseDTO(errorCode, errorCode.getDefaultMessage());
        return ResponseEntity.status(errorResponse.error().getHttpStatus()).body(errorResponse);
    }

}

