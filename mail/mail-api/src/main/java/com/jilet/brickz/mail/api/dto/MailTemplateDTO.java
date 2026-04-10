package com.jilet.brickz.mail.api.dto;

import java.util.Map;
import java.util.Locale;

public record MailTemplateDTO(
        String from,
        String[] to,
        String[] cc,
        String[] bcc,
        String subject,
        String templateName,
        Map<String, Object> model,
        Locale locale
) {}

