package com.jilet.brickz.gateway.dto.security;

public record ActivateAccountDTO (
   String accountId,
   String activationToken
) {}
