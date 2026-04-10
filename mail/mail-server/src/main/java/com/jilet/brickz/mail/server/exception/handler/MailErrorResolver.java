package com.jilet.brickz.mail.server.exception.handler;

import com.jilet.brickz.exception.handler.BrickzBaseExceptionResolver;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Log4j2
@RestControllerAdvice
public class MailErrorResolver extends BrickzBaseExceptionResolver {

    public MailErrorResolver(MailErrorHandlers mailErrorHandlers) {
        super(mailErrorHandlers);
    }

}

