package com.jilet.brickz.gateway.exception.code;

import com.jilet.brickz.exception.api.BrickzErrorCode;
import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.gateway.exception.type.GatewayErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AccountCreationErrorCode implements BrickzErrorCode {
    REGISTRATION_FIELD_UNAVAILABLE(HttpStatus.BAD_REQUEST, "One or more registration fields are invalid or unavailable"),
    PASSWORD_UNACCEPTABLE(HttpStatus.BAD_REQUEST, "Password unacceptable"),
    NICKNAME_UNACCEPTABLE(HttpStatus.BAD_REQUEST, "Nickname unacceptable"),
    PHONE_NUMBER_UNACCEPTABLE(HttpStatus.BAD_REQUEST, "Phone number unacceptable");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    @Override
    public BrickzErrorType getType() {
        return GatewayErrorType.ACCOUNT_CREATION_ERROR;
    }
}

