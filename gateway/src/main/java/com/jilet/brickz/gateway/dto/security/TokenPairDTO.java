package com.jilet.brickz.gateway.dto.security;

public record TokenPairDTO(
        String accessToken,
        String refreshToken
) {}
