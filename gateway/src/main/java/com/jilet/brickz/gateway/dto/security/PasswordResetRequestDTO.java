package com.jilet.brickz.gateway.dto.security;

public record PasswordResetRequestDTO(
        String username,
        String newPassword
) {}

