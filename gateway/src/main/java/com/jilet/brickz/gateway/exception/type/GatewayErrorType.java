package com.jilet.brickz.gateway.exception.type;

import com.jilet.brickz.exception.api.BrickzErrorType;

public enum GatewayErrorType implements BrickzErrorType {
    JWT_ERROR,
    ACCOUNT_ACCESSIBILITY_ERROR,
    ACCOUNT_CREATION_ERROR,
    RATE_LIMIT_ERROR
}

