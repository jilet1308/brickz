package com.jilet.brickz.gateway.configuration.security;

import com.jilet.brickz.gateway.exception.code.AccountAccessibilityErrorCode;
import com.jilet.brickz.exception.dto.ErrorResponseDTO;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull AuthenticationException authException
    ) throws IOException {
        AccountAccessibilityErrorCode errorCode = AccountAccessibilityErrorCode.AUTHENTICATION_REQUIRED;
        ErrorResponseDTO body = new ErrorResponseDTO(errorCode, "Authentication is required");

        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}


