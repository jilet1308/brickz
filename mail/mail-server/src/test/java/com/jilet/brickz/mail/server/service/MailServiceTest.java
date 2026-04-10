package com.jilet.brickz.mail.server.service;

import com.jilet.brickz.mail.api.dto.MailTemplateDTO;
import freemarker.template.Configuration;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MailServiceTest {

    @Mock
    private JavaMailSender javaMailSender;

    private MailService mailService;

    @BeforeEach
    void setUp() {
        Configuration freemarkerConfiguration = new Configuration(Configuration.VERSION_2_3_32);
        freemarkerConfiguration.setClassLoaderForTemplateLoading(getClass().getClassLoader(), "mail-templates");
        freemarkerConfiguration.setDefaultEncoding("UTF-8");
        freemarkerConfiguration.setLocalizedLookup(true);
        freemarkerConfiguration.setLocale(Locale.ENGLISH);

        when(javaMailSender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));

        mailService = new MailService(javaMailSender, freemarkerConfiguration);
    }

    @Test
    void sendTemplated_usesLocaleSpecificTemplateWhenLocaleProvided() throws Exception {
        MailTemplateDTO dto = new MailTemplateDTO(
                "noreply@brickz.test",
                new String[]{"user@brickz.test"},
                new String[]{},
                new String[]{},
                "Activate your account",
                "account-activation.ftl",
                templateModel(),
                Locale.forLanguageTag("tr")
        );

        mailService.sendTemplated(dto);

        ArgumentCaptor<MimeMessage> messageCaptor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender).send(messageCaptor.capture());
        String html = readBody(messageCaptor.getValue());

        assertTrue(html.contains("Hesabi etkinlestir"), html);
    }

    @Test
    void sendTemplated_fallsBackToDefaultLocaleWhenLocaleMissing() throws Exception {
        MailTemplateDTO dto = new MailTemplateDTO(
                "noreply@brickz.test",
                new String[]{"user@brickz.test"},
                new String[]{},
                new String[]{},
                "Activate your account",
                "account-activation.ftl",
                templateModel(),
                null
        );

        mailService.sendTemplated(dto);

        ArgumentCaptor<MimeMessage> messageCaptor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender).send(messageCaptor.capture());
        String html = readBody(messageCaptor.getValue());

        assertTrue(html.contains("Thanks for joining Brickz"));
    }

    private static Map<String, Object> templateModel() {
        return Map.of(
                "name", "Test User",
                "activationUrl", "https://brickz.test/activate?token=abc",
                "expirationMinutes", 30
        );
    }

    private static String readBody(MimeMessage mimeMessage) throws Exception {
        Object content = mimeMessage.getContent();
        if (content instanceof String body) {
            return body;
        }

        throw new IOException("Expected HTML body as String but got: " + content.getClass().getName());
    }
}

