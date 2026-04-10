package com.jilet.brickz.exception.api;

import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import org.springframework.http.ResponseEntity;

public interface ExternalErrorHandler {
        ResponseEntity<ErrorResponseDTO> handleError(Exception ex);
}
