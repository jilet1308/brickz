package com.jilet.brickz.gateway.controller.security;

import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.exception.code.RateLimitErrorCode;
import com.jilet.brickz.gateway.dto.security.AccountCreateDTO;
import com.jilet.brickz.gateway.dto.security.ActivateAccountDTO;
import com.jilet.brickz.gateway.service.security.AccountService;
import com.jilet.brickz.gateway.service.security.RequestRateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
@RefreshScope
public class AccountController {

    private static final String REGISTER_BUCKET = "register";

    private final AccountService accountService;
    private final RequestRateLimitService requestRateLimitService;

    @Value("${brickz.security.registration-rate-limit.max-requests:5}")
    private int registerMaxRequests;

    @Value("${brickz.security.registration-rate-limit.window-seconds:3600}")
    private long registerWindowSeconds;

    @PostMapping(path = "/register", version = "1.0+")
    public ResponseEntity<Void> registerV1(@RequestBody AccountCreateDTO dto, HttpServletRequest request){
        if (requestRateLimitService.isRateLimited(REGISTER_BUCKET, request.getRemoteAddr(), registerMaxRequests, registerWindowSeconds)) {
            throw new BrickzRuntimeException(
                    RateLimitErrorCode.TOO_MANY_REGISTRATION_ATTEMPTS,
                    "Too many registration attempts"
            );
        }
        accountService.createStandardAccount(dto);
        return ResponseEntity.ok().build();
    }

    @PostMapping(path = "/activate", version = "1.0+")
    public ResponseEntity<Void> activateAccountV1(@RequestParam String activationCode) {
        accountService.activateAccount(activationCode);
        return ResponseEntity.ok().build();
    }

}
