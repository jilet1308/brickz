package com.jilet.brickz.exception.api;


import org.springframework.http.HttpStatus;

public interface BrickzExceptionAPI {
    BrickzErrorType getErrorType();
    BrickzErrorCode getErrorCode();
    HttpStatus getHttpStatus();
    String getMessage();
}
