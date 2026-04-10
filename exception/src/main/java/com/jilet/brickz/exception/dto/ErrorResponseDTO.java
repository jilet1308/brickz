package com.jilet.brickz.exception.dto;

import com.jilet.brickz.exception.api.BrickzErrorCode;

public record ErrorResponseDTO(
        BrickzErrorCode error,
        String message
) {}
