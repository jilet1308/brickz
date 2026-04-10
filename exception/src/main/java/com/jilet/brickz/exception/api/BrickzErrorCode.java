package com.jilet.brickz.exception.api;

import org.springframework.http.HttpStatus;

public interface BrickzErrorCode {
    BrickzErrorType getType();
    HttpStatus getHttpStatus();
    String getDefaultMessage();
}
