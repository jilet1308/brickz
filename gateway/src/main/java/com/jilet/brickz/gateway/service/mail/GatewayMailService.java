package com.jilet.brickz.gateway.service.mail;

import com.jilet.brickz.mail.api.MailAPI;
import com.jilet.brickz.mail.api.dto.MailBasicDTO;
import com.jilet.brickz.mail.api.dto.MailCustomDTO;
import com.jilet.brickz.mail.api.dto.MailTemplateDTO;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.concurrent.CompletableFuture;

@Log4j2
@Service
public class GatewayMailService implements MailAPI {

    private final Integer maxAttempts;
    private final RestClient restClient;

    public GatewayMailService(
            RestClient.Builder restClientBuilder,
            @Value("${brickz.mail-server.base-url:http://localhost:9010}") String mailServerBaseUrl,
            @Value("${brickz.mail-server.max-retries:3}") Integer maxAttempts) {
        this.restClient = restClientBuilder.baseUrl(mailServerBaseUrl).build();
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void sendBasic(MailBasicDTO dto) {
        dispatchAsync("basic", () -> sendRequest(MailAPI.BASIC, dto));
    }

    @Override
    public void sendTemplated(MailTemplateDTO dto) {
        dispatchAsync("templated", () -> sendRequest(MailAPI.TEMPLATED, dto));
    }

    @Override
    public void sendCustom(MailCustomDTO dto) {
        dispatchAsync("custom-html", () -> sendRequest(MailAPI.CUSTOM_HTML, dto));
    }

    void dispatchAsync(String mailType, Runnable request) {
        CompletableFuture.runAsync(() -> tryRequestWithRetries(mailType, request));
    }

    void tryRequestWithRetries(String mailType, Runnable request) {
        RuntimeException lastFailure = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                request.run();
                return;
            } catch (RuntimeException ex) {
                lastFailure = ex;
            }
        }

        logRetryFailure(mailType, lastFailure);
    }

    void sendRequest(String endpointPath, Object dto) {
        restClient.post()
                .uri(MAIL_ENDPOINT_REQUEST_MAPPING + endpointPath)
                .body(dto)
                .retrieve()
                .toBodilessEntity();
    }

    void logRetryFailure(String mailType, RuntimeException ex) {
        log.error("Mail '{}' request failed after {} attempts.", mailType, maxAttempts, ex);
    }
}
