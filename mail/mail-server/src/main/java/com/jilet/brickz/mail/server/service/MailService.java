package com.jilet.brickz.mail.server.service;

import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.mail.server.exception.code.MailSendingErrorCode;
import com.jilet.brickz.mail.api.MailAPI;
import com.jilet.brickz.mail.api.dto.MailBasicDTO;
import com.jilet.brickz.mail.api.dto.MailCustomDTO;
import com.jilet.brickz.mail.api.dto.MailTemplateDTO;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Log4j2
@Service
@RequiredArgsConstructor
public class MailService implements MailAPI {

    //age-old IntelliJ issue (rwaaaaaaaaaaggghhhhh), actually gets autowired
    private final JavaMailSender javaMailSender;
    private final Configuration freemarkerConfiguration;

    @Override
    public void sendBasic(MailBasicDTO dto) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(dto.to());
        message.setCc(dto.cc());
        message.setBcc(dto.bcc());
        message.setSubject(dto.subject());
        message.setText(dto.text());

        try{
            javaMailSender.send(message);
        }
        catch (MailException ex){
            log.error("Exception occurred when sending a basic mail", ex);
            throw new BrickzRuntimeException(MailSendingErrorCode.MAIL_ERROR, "Error while sending basic mail.", ex);
        }
    }

    @Override
    public void sendTemplated(MailTemplateDTO dto) {
        try {
            String htmlBody = renderTemplate(dto.templateName(), dto.model(), dto.locale());
            sendHtmlMail(dto.from(), dto.to(), dto.cc(), dto.bcc(), dto.subject(), htmlBody);
        } catch (IOException | TemplateException | MessagingException | MailException ex) {
            log.error("Exception occurred when sending an HTML template mail", ex);
            throw new BrickzRuntimeException(MailSendingErrorCode.MAIL_ERROR, "Error while sending HTML template mail.", ex);
        }
    }

    @Override
    public void sendCustom(MailCustomDTO dto) {
        try {
            sendHtmlMail(dto.from(), dto.to(), dto.cc(), dto.bcc(), dto.subject(), dto.htmlBody());
        } catch (MessagingException | MailException ex) {
            log.error("Exception occurred when sending a custom HTML mail", ex);
            throw new BrickzRuntimeException(MailSendingErrorCode.MAIL_ERROR, "Error while sending custom HTML mail.", ex);
        }
    }

    private void sendHtmlMail(String from, String[] to, String[] cc, String[] bcc, String subject, String htmlBody)
            throws MessagingException {
        MimeMessageHelper message = new MimeMessageHelper(
                javaMailSender.createMimeMessage(),
                StandardCharsets.UTF_8.name()
        );
        message.setFrom(from);
        message.setTo(to);
        message.setCc(cc);
        message.setBcc(bcc);
        message.setSubject(subject);
        message.setText(htmlBody, true);

        javaMailSender.send(message.getMimeMessage());
    }

    private String renderTemplate(String templateName, Map<String, Object> model, Locale locale) throws IOException, TemplateException {
        Locale requestedLocale = locale != null ? locale : freemarkerConfiguration.getLocale();
        Template template = resolveTemplate(templateName, requestedLocale);
        StringWriter writer = new StringWriter();
        template.process(model, writer);
        return writer.toString();
    }

    private Template resolveTemplate(String templateName, Locale locale) throws IOException {
        IOException lastException = null;

        for (String candidate : buildTemplateCandidates(templateName, locale)) {
            try {
                return freemarkerConfiguration.getTemplate(candidate, Locale.ROOT);
            } catch (IOException ex) {
                lastException = ex;
            }
        }

        throw lastException != null ? lastException : new IOException("Template could not be resolved: " + templateName);
    }

    private List<String> buildTemplateCandidates(String templateName, Locale locale) {
        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        String normalizedTemplateName = templateName.endsWith(".ftl") ? templateName : templateName + ".ftl";

        if (normalizedTemplateName.contains("/")) {
            candidates.add(normalizedTemplateName);
            return new ArrayList<>(candidates);
        }

        Locale defaultLocale = freemarkerConfiguration.getLocale() != null
                ? freemarkerConfiguration.getLocale()
                : Locale.ENGLISH;

        String requestedLanguage = locale != null ? locale.getLanguage() : defaultLocale.getLanguage();
        if (requestedLanguage != null && !requestedLanguage.isBlank()) {
            candidates.add(requestedLanguage + "/" + normalizedTemplateName);
        }

        String defaultLanguage = defaultLocale.getLanguage();
        if (defaultLanguage != null && !defaultLanguage.isBlank() && !defaultLanguage.equals(requestedLanguage)) {
            candidates.add(defaultLanguage + "/" + normalizedTemplateName);
        }

        // fallback if any template is still in the root folder.
        candidates.add(normalizedTemplateName);

        return new ArrayList<>(candidates);
    }

}
