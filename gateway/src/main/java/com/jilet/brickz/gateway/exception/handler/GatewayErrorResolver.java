package com.jilet.brickz.gateway.exception.handler;

import com.jilet.brickz.gateway.exception.code.AccountCreationErrorCode;
import com.jilet.brickz.gateway.exception.code.RateLimitErrorCode;
import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import com.jilet.brickz.exception.handler.BrickzBaseExceptionResolver;
import com.jilet.brickz.gateway.exception.handler.external.UsernameNotFoundErrorHandler;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.resilience.InvocationRejectedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Log4j2
@RestControllerAdvice
public class GatewayErrorResolver extends BrickzBaseExceptionResolver {

    private static final String LOGIN_PATH = "/api/auth/login";
    private static final String REFRESH_PATH = "/api/auth/refresh";
    private static final String REGISTER_PATH = "/api/account/register";

    private final UsernameNotFoundErrorHandler usernameNotFoundErrorHandler;

    public GatewayErrorResolver(
            UsernameNotFoundErrorHandler usernameNotFoundErrorHandler,
            GatewayErrorHandlers gatewayErrorHandlers) {
        super(gatewayErrorHandlers);
        this.usernameNotFoundErrorHandler = usernameNotFoundErrorHandler;
    }

    @ExceptionHandler(InvocationRejectedException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvocationRejectedException(
            InvocationRejectedException ex,
            HttpServletRequest request
    ) {
        String requestPath = request.getServletPath();
        RateLimitErrorCode errorCode = mapRateLimitCodeForPath(requestPath);
        String message;
        if (errorCode == null) {
            log.warn("Invocation rejected by resilience limits for unclassified path [{}]", requestPath, ex);
            errorCode = RateLimitErrorCode.TOO_MANY_LOGIN_ATTEMPTS;
            message = "Too many requests. Please try again later.";
        } else {
            log.warn("Invocation rejected by resilience limits for path [{}]", requestPath, ex);
            message = errorCode.getDefaultMessage();
        }
        ErrorResponseDTO dto = new ErrorResponseDTO(
                errorCode,
                message
        );
        return ResponseEntity.status(errorCode.getHttpStatus()).body(dto);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataIntegrityViolationException(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        String requestPath = request.getServletPath();
        if (!isDuplicateRegistrationConflict(ex, requestPath)) {
            log.warn("Unhandled data integrity violation for path [{}]", requestPath, ex);
            throw ex;
        }

        log.warn("Concurrent duplicate registration conflict detected for path [{}]", requestPath, ex);
        AccountCreationErrorCode errorCode = AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE;
        ErrorResponseDTO dto = new ErrorResponseDTO(
                errorCode,
                "Registration field is unavailable."
        );
        return ResponseEntity.status(errorCode.getHttpStatus()).body(dto);
    }

    private RateLimitErrorCode mapRateLimitCodeForPath(String requestPath) {
        if (LOGIN_PATH.equals(requestPath)) {
            return RateLimitErrorCode.TOO_MANY_LOGIN_ATTEMPTS;
        }
        if (REFRESH_PATH.equals(requestPath)) {
            return RateLimitErrorCode.TOO_MANY_REFRESH_ATTEMPTS;
        }
        if (REGISTER_PATH.equals(requestPath)) {
            return RateLimitErrorCode.TOO_MANY_REGISTRATION_ATTEMPTS;
        }
        return null;
    }

    private boolean isDuplicateRegistrationConflict(DataIntegrityViolationException ex, String requestPath) {
        if (!REGISTER_PATH.equals(requestPath)) {
            return false;
        }

        String flattenedMessage = flattenExceptionMessages(ex).toLowerCase();
        return flattenedMessage.contains("duplicate")
                || flattenedMessage.contains("unique")
                || flattenedMessage.contains("uk_t_account_username")
                || flattenedMessage.contains("uk_t_account_mail_address")
                || flattenedMessage.contains("uk_t_account_phone_number");
    }

    private String flattenExceptionMessages(Throwable ex) {
        StringBuilder builder = new StringBuilder();
        Throwable cursor = ex;
        while (cursor != null) {
            if (cursor.getMessage() != null) {
                builder.append(cursor.getMessage()).append(' ');
            }
            cursor = cursor.getCause();
        }
        return builder.toString();
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleUsernameNotFoundException(UsernameNotFoundException ex) {
        return usernameNotFoundErrorHandler.handleError(ex);
    }

}
