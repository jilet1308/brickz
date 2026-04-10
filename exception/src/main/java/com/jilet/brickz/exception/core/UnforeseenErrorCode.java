package com.jilet.brickz.exception.core;

import com.jilet.brickz.exception.api.BrickzErrorCode;
import com.jilet.brickz.exception.api.BrickzErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum UnforeseenErrorCode implements BrickzErrorCode {
    UNFORESEEN_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred. Please try again later.");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    @Override
    public BrickzErrorType getType() {
        return UnforeseenErrorType.UNFORESEEN_ERROR;
    }
}

