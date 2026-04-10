package com.jilet.brickz.mail.server.exception.handler;

import com.jilet.brickz.exception.api.InternalErrorHandler;
import com.jilet.brickz.exception.handler.BrickzErrorHandlers;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MailErrorHandlers extends BrickzErrorHandlers {

    public MailErrorHandlers(List<InternalErrorHandler<?>> handlers) {
        super(handlers);
    }

}

