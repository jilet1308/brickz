package com.jilet.brickz.gateway.dto.security;

public record LoginRequestDTO(
        String username,
        String password
) {}
