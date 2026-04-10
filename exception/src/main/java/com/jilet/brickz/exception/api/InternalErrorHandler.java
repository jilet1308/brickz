package com.jilet.brickz.exception.api;

import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import org.springframework.http.ResponseEntity;

public interface InternalErrorHandler<C extends BrickzErrorCode> {
    BrickzErrorType getHandledErrorType();
    Class<C> getHandledErrorCodeClass();

    ResponseEntity<ErrorResponseDTO> handleTypedError(BrickzExceptionAPI ex, C errorCode);

    default ResponseEntity<ErrorResponseDTO> handleError(BrickzExceptionAPI ex) {
        if (!getHandledErrorCodeClass().isInstance(ex.getErrorCode())) {
            throw new IllegalStateException(
                    "Handler for " + getHandledErrorType() + " expected " + getHandledErrorCodeClass().getSimpleName()
                            + " but received " + ex.getErrorCode().getClass().getSimpleName()
            );
        }
        C typedCode = getHandledErrorCodeClass().cast(ex.getErrorCode());
        return handleTypedError(ex, typedCode);
    }
}
