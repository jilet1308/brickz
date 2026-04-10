package com.jilet.brickz.exception.handler;


import com.jilet.brickz.exception.core.UnforeseenErrorCode;
import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import com.jilet.brickz.exception.api.ExternalErrorHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;

@Log4j2
@RequiredArgsConstructor
public class UnforeseenErrorHandler implements ExternalErrorHandler {

    @Override
    public ResponseEntity<ErrorResponseDTO> handleError(Exception ex) {
        log.error("An unexpected error occurred", ex);
        ErrorResponseDTO errorResponse = new ErrorResponseDTO(UnforeseenErrorCode.UNFORESEEN_ERROR, UnforeseenErrorCode.UNFORESEEN_ERROR.getDefaultMessage());
        return ResponseEntity.status(errorResponse.error().getHttpStatus()).body(errorResponse);
    }

}
