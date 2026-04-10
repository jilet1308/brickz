package com.jilet.brickz.mail.server.exception.code;

import com.jilet.brickz.exception.api.BrickzErrorCode;
import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.mail.server.exception.type.MailErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum MailSendingErrorCode implements BrickzErrorCode {
    MAIL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to send email. Please try again later.");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    @Override
    public BrickzErrorType getType() {
        return MailErrorType.MAIL_SENDING_ERROR;
    }
}

