package com.jilet.brickz.gateway.exception.handler;

import com.jilet.brickz.exception.api.InternalErrorHandler;
import com.jilet.brickz.exception.handler.BrickzErrorHandlers;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GatewayErrorHandlers extends BrickzErrorHandlers {

    public GatewayErrorHandlers(List<InternalErrorHandler<?>> handlers){
        super(handlers);
    }

}
