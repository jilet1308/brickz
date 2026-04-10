package com.jilet.brickz.exception.handler;


import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import com.jilet.brickz.exception.api.InternalErrorHandler;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;

@Log4j2
public class BrickzBaseExceptionResolver {

    private final BrickzErrorHandlers errorHandlers;
    private final UnforeseenErrorHandler unforeseenErrorHandler;

    public BrickzBaseExceptionResolver(BrickzErrorHandlers errorHandlers){
        this.errorHandlers = errorHandlers;
        this.unforeseenErrorHandler = new UnforeseenErrorHandler();
    }

    @ExceptionHandler(BrickzRuntimeException.class)
    public ResponseEntity<ErrorResponseDTO> handleBrickzRuntimeException(BrickzRuntimeException ex){
        InternalErrorHandler<?> handler = errorHandlers.getForType(ex.getErrorType());
        if (handler == null) {
            log.error("No InternalErrorHandler registered for BrickzErrorType-{} :", ex.getErrorType(), ex);
            return unforeseenErrorHandler.handleError(ex);
        }
        return handler.handleError(ex);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleUnforeseenException(Exception ex) {
        return unforeseenErrorHandler.handleError(ex);
    }
}
