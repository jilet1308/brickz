package com.jilet.brickz.exception.core;


import com.jilet.brickz.exception.api.BrickzErrorCode;
import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.exception.api.BrickzExceptionAPI;
import lombok.Getter;
import org.springframework.http.HttpStatus;

public class BrickzRuntimeException extends RuntimeException implements BrickzExceptionAPI {

    @Getter
    private final BrickzErrorType errorType;

    @Getter
    private final BrickzErrorCode errorCode;

    public BrickzRuntimeException(BrickzErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.errorType = errorCode.getType();
    }

    public BrickzRuntimeException(BrickzErrorCode errorCode, String message, Throwable cause){
        super(message, cause);
        this.errorCode = errorCode;
        this.errorType = errorCode.getType();
    }

    @Override
    public HttpStatus getHttpStatus(){
        return this.errorCode.getHttpStatus();
    }
}
