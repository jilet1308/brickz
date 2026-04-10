package com.jilet.brickz.gateway.enumeration.security;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BrickzStandardRole {
    STANDARD_USER("STANDARD_USER"),
    ADMIN("ADMIN");

    private final String name;
}
