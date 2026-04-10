package com.jilet.brickz.gateway.controller.security;

import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.exception.code.RateLimitErrorCode;
import com.jilet.brickz.gateway.dto.security.AccessTokenResponseDTO;
import com.jilet.brickz.gateway.dto.security.LoginRequestDTO;
import com.jilet.brickz.gateway.dto.security.TokenPairDTO;
import com.jilet.brickz.gateway.service.security.AccountService;
import com.jilet.brickz.gateway.service.security.JwtService;
import com.jilet.brickz.gateway.service.security.RequestRateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.web.csrf.CsrfToken;

import static com.jilet.brickz.gateway.service.security.JwtService.REFRESH_COOKIE_NAME;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@RefreshScope
public class AuthController {

    private static final String LOGIN_BUCKET = "login";
    private static final String REFRESH_BUCKET = "refresh";

    private final AccountService accountService;
    private final JwtService jwtService;
    private final RequestRateLimitService requestRateLimitService;

    @Value("${brickz.security.login-rate-limit.max-requests:20}")
    private int loginMaxRequests;

    @Value("${brickz.security.login-rate-limit.window-seconds:60}")
    private long loginWindowSeconds;

    @Value("${brickz.security.refresh-rate-limit.max-requests:30}")
    private int refreshMaxRequests;

    @Value("${brickz.security.refresh-rate-limit.window-seconds:60}")
    private long refreshWindowSeconds;

    @GetMapping(path = "/csrf", version = "1.0+")
    public ResponseEntity<Void> csrfV1(CsrfToken csrfToken) {
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/refresh", version = "1.0+")
    public ResponseEntity<AccessTokenResponseDTO> refreshTokenV1(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken,
            HttpServletRequest request) {
        if (requestRateLimitService.isRateLimited(REFRESH_BUCKET, request.getRemoteAddr(), refreshMaxRequests, refreshWindowSeconds)) {
            throw new BrickzRuntimeException(
                    RateLimitErrorCode.TOO_MANY_REFRESH_ATTEMPTS,
                    "Too many token refresh attempts"
            );
        }
        TokenPairDTO tokenPair = jwtService.refreshToken(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtService.buildRefreshTokenCookie(tokenPair.refreshToken()).toString())
                .body(new AccessTokenResponseDTO(tokenPair.accessToken()));
    }

    @PostMapping(path = "/login", version = "1.0+")
    public ResponseEntity<AccessTokenResponseDTO> loginV1(@RequestBody LoginRequestDTO dto, HttpServletRequest request){
        if (requestRateLimitService.isRateLimited(LOGIN_BUCKET, request.getRemoteAddr(), loginMaxRequests, loginWindowSeconds)) {
            throw new BrickzRuntimeException(
                    RateLimitErrorCode.TOO_MANY_LOGIN_ATTEMPTS,
                    "Too many login attempts"
            );
        }
        TokenPairDTO tokenPair = accountService.loginAccount(dto);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtService.buildRefreshTokenCookie(tokenPair.refreshToken()).toString())
                .body(new AccessTokenResponseDTO(tokenPair.accessToken()));
    }

    @PostMapping(path = "/logout", version = "1.0+")
    public ResponseEntity<Void> logoutV1(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader,
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken) {
        accountService.logout(authorizationHeader, refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtService.buildRefreshTokenClearCookie().toString())
                .build();
    }



//TODO: Should do that after the mail service is up
//    @PostMapping(path = "/reset-password", version = "1.0+")
//    public ResponseEntity<Void> resetPasswordV1(@RequestBody PasswordResetRequestDTO dto){
//        accountService.resetPassword(dto);
//        return ResponseEntity.ok().build();
//    }

}
