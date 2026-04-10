package com.jilet.brickz.exception.handler;

import com.jilet.brickz.exception.api.BrickzErrorType;
import com.jilet.brickz.exception.api.InternalErrorHandler;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class BrickzErrorHandlers {

    private final ConcurrentMap<BrickzErrorType, InternalErrorHandler<?>> handlers = new ConcurrentHashMap<>();

    public BrickzErrorHandlers(List<InternalErrorHandler<?>> internalErrorHandlers) {
        for(var internalHandler : internalErrorHandlers){
            if (handlers.containsKey(internalHandler.getHandledErrorType())){
                throw new IllegalStateException("Duplicated error-type handlers for error-type!: " + internalHandler.getHandledErrorType());
            }
            handlers.putIfAbsent(internalHandler.getHandledErrorType(), internalHandler);
        }
    }

    public InternalErrorHandler<?> getForType(BrickzErrorType errorType){
        return handlers.get(errorType);
    }

}
