package com.jilet.brickz.mail.server.exception.handler.internal;

import com.jilet.brickz.exception.api.BrickzExceptionAPI;
import com.jilet.brickz.exception.api.InternalErrorHandler;
import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.mail.server.exception.code.MailSendingErrorCode;
import com.jilet.brickz.mail.server.exception.type.MailErrorType;
import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import lombok.NoArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Log4j2
@Component
@NoArgsConstructor
public class MailSendingErrorHandler implements InternalErrorHandler<MailSendingErrorCode> {

    @Override
    public BrickzErrorType getHandledErrorType() {
        return MailErrorType.MAIL_SENDING_ERROR;
    }

    @Override
    public Class<MailSendingErrorCode> getHandledErrorCodeClass() {
        return MailSendingErrorCode.class;
    }

    @Override
    public ResponseEntity<ErrorResponseDTO> handleTypedError(BrickzExceptionAPI ex, MailSendingErrorCode errorCode) {
        log.error("Mail sending error caught by MailSendingErrorHandler:", ex);
        ErrorResponseDTO errorResponse = new ErrorResponseDTO(errorCode, errorCode.getDefaultMessage());
        return ResponseEntity.status(ex.getHttpStatus()).body(errorResponse);
    }

}

