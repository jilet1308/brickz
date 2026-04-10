package com.jilet.brickz.mail.api.dto;

public record MailBasicDTO(
        String from,
        String[] to,
        String[] cc,
        String[] bcc,
        String subject,
        String text
) {}
