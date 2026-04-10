package com.jilet.brickz.gateway.service.mail;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.client.RestClient;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GatewayMailServiceTest {

    @Mock
    private RestClient.Builder restClientBuilder;
    @Mock
    private RestClient restClient;

    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);

        when(restClientBuilder.baseUrl(anyString())).thenReturn(restClientBuilder);
        when(restClientBuilder.build()).thenReturn(restClient);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void tryRequestWithRetries_shouldAttemptThreeTimesAndLogError_whenAllAttemptsFail() {
        GatewayMailService service = spy(new GatewayMailService(restClientBuilder, "http://localhost:9010", 3));
        AtomicInteger attempts = new AtomicInteger(0);

        doNothing().when(service).logRetryFailure(anyString(), any(RuntimeException.class));

        service.tryRequestWithRetries("basic", () -> {
            attempts.incrementAndGet();
            throw new RuntimeException("mail server unavailable");
        });

        assertEquals(3, attempts.get());
        verify(service, times(1)).logRetryFailure(anyString(), any(RuntimeException.class));
    }

    @Test
    void tryRequestWithRetries_shouldStopRetrying_whenAttemptSucceeds() {
        GatewayMailService service = spy(new GatewayMailService(restClientBuilder, "http://localhost:9010", 3));
        AtomicInteger attempts = new AtomicInteger(0);

        service.tryRequestWithRetries("basic", () -> {
            if (attempts.incrementAndGet() < 2) {
                throw new RuntimeException("temporary network issue");
            }
        });

        assertEquals(2, attempts.get());
        verify(service, never()).logRetryFailure(anyString(), any(RuntimeException.class));
    }
}
