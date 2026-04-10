package com.jilet.brickz.mail.api.dto;

public record MailCustomDTO(
        String from,
        String[] to,
        String[] cc,
        String[] bcc,
        String subject,
        String htmlBody
) {}
