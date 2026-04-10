package com.jilet.brickz.gateway.dto.security;

public record AccountCreateDTO(
        String username,
        String password,
        String nickname,
        String mailAddress,
        String phoneNumber
){}
