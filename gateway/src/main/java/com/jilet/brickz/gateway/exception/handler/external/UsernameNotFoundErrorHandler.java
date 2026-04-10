package com.jilet.brickz.gateway.exception.handler.external;


import com.jilet.brickz.gateway.exception.code.AccountAccessibilityErrorCode;
import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import com.jilet.brickz.exception.api.ExternalErrorHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Log4j2
@Component
@RequiredArgsConstructor
public class UsernameNotFoundErrorHandler implements ExternalErrorHandler {

    @Override
    public ResponseEntity<ErrorResponseDTO> handleError(Exception ex) {
        log.error("Username not found: ", ex);
        ErrorResponseDTO errorResponse = new ErrorResponseDTO(
                AccountAccessibilityErrorCode.BAD_CREDENTIALS,
                "Bad credentials"
        );
        return ResponseEntity.status(errorResponse.error().getHttpStatus()).body(errorResponse);
    }

}
