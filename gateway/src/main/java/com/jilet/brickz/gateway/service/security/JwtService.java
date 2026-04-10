package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.exception.code.AccountAccessibilityErrorCode;
import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.exception.code.JwtErrorCode;
import com.jilet.brickz.gateway.dto.security.TokenPairDTO;
import com.jilet.brickz.gateway.repository.security.AccountRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Log4j2
@Service
@Lazy(false)
@RefreshScope
public class JwtService {

    private static final String CLAIM_TOKEN_TYPE = "token_type";
    private static final String CLAIM_TOKEN_FAMILY = "token_family";
    private static final String TOKEN_TYPE_ACCESS = "access";
    private static final String TOKEN_TYPE_REFRESH = "refresh";
    public static final String REFRESH_COOKIE_NAME = "refresh_token";
    private static final String REFRESH_COOKIE_PATH = "/api/auth";

    private static final Pattern KID_HEADER_PATTERN = Pattern.compile("\"kid\"\\s*:\\s*\"([^\"]+)\"");

    private final Map<String, SecretKey> verificationKeys;
    private final String activeKid;
    private final SecretKey activeSigningKey;
    private final long accessTokenExpirationMs;
    private final long refreshTokenExpirationMs;
    private final String issuer;
    private final String audience;
    private final String refreshCookieSameSite;
    private final boolean refreshCookieSecure;
    private final long allowedClockSkewMs;
    private final JwtTokenStateService jwtTokenStateService;
    private final AccountRepository accountRepository;

    public JwtService(
            JwtTokenStateService jwtTokenStateService,
            AccountRepository accountRepository,
            @Value("${jwt.active-kid}") String activeKid,
            @Value("${jwt.keys:}") String jwtKeys,
            @Value("${jwt.access-token.expiration-ms}") long accessTokenExpirationMs,
            @Value("${jwt.refresh-token.expiration-ms}") long refreshTokenExpirationMs,
            @Value("${jwt.issuer}") String issuer,
            @Value("${jwt.audience}") String audience,
            @Value("${brickz.security.refresh-cookie.same-site:None}") String refreshCookieSameSite,
            @Value("${brickz.security.refresh-cookie.secure:true}") boolean refreshCookieSecure,
            @Value("${jwt.allowed-clock-skew-ms}") long allowedClockSkewMs
    ) {
        this.activeKid = Objects.requireNonNull(activeKid, "jwt.active-kid must be configured").trim();
        if (this.activeKid.isEmpty()) {
            throw new IllegalStateException("jwt.active-kid must not be blank");
        }
        this.verificationKeys = parseSigningKeys(jwtKeys);
        this.activeSigningKey = verificationKeys.get(this.activeKid);
        if (this.activeSigningKey == null) {
            throw new IllegalStateException("jwt.active-kid is not present in jwt.keys");
        }

        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
        this.issuer = issuer;
        this.audience = audience;
        this.refreshCookieSameSite = normalizeSameSite(refreshCookieSameSite);
        this.refreshCookieSecure = refreshCookieSecure;
        this.allowedClockSkewMs = Math.max(0L, allowedClockSkewMs);
        this.jwtTokenStateService = jwtTokenStateService;
        this.accountRepository = accountRepository;
    }

    public ResponseCookie buildRefreshTokenCookie(String refreshToken) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite(refreshCookieSameSite)
                .path(REFRESH_COOKIE_PATH)
                .maxAge(Math.max(0L, refreshTokenExpirationMs / 1000))
                .build();
    }

    public ResponseCookie buildRefreshTokenClearCookie() {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite(refreshCookieSameSite)
                .path(REFRESH_COOKIE_PATH)
                .maxAge(0)
                .build();
    }

    public TokenPairDTO issueTokenPair(String subject) {
        return issueTokenPair(subject, Map.of());
    }

    public TokenPairDTO issueTokenPair(String subject, Map<String, Object> claims) {
        String tokenFamily = UUID.randomUUID().toString();
        String refreshTokenId = UUID.randomUUID().toString();

        String accessToken = buildToken(subject, claims, TOKEN_TYPE_ACCESS, tokenFamily, UUID.randomUUID().toString(), accessTokenExpirationMs);
        String refreshToken = buildToken(subject, claims, TOKEN_TYPE_REFRESH, tokenFamily, refreshTokenId, refreshTokenExpirationMs);

        Instant refreshExpiresAt = extractExpiration(refreshToken).toInstant();
        jwtTokenStateService.registerRefreshTokenFamily(tokenFamily, refreshTokenId, refreshExpiresAt);

        return new TokenPairDTO(accessToken, refreshToken);
    }

    public TokenPairDTO refreshTokenPair(String refreshToken) {
        Claims claims = extractAndValidateRefreshClaims(refreshToken);

        String subject = claims.getSubject();
        var account = accountRepository.findNonDeletedByUsernameWithRolesAndAuthorities(subject)
                .orElseThrow(() -> new BrickzRuntimeException(AccountAccessibilityErrorCode.BAD_CREDENTIALS, "Bad credentials"));
        ensureAccountIsAccessible(account.getEnabled(), account.getExpired(), account.getLocked());

        String tokenFamily = claims.get(CLAIM_TOKEN_FAMILY, String.class);
        String currentRefreshJti = claims.getId();

        String nextRefreshJti = UUID.randomUUID().toString();
        String nextAccessToken = buildToken(subject, Map.of(), TOKEN_TYPE_ACCESS, tokenFamily, UUID.randomUUID().toString(), accessTokenExpirationMs);
        String nextRefreshToken = buildToken(subject, Map.of(), TOKEN_TYPE_REFRESH, tokenFamily, nextRefreshJti, refreshTokenExpirationMs);

        boolean rotated = jwtTokenStateService.rotateRefreshToken(
                tokenFamily,
                currentRefreshJti,
                nextRefreshJti,
                extractExpiration(nextRefreshToken).toInstant(),
                claims.getExpiration().toInstant()
        );

        if (!rotated) {
            log.error("Refresh token replay detected for family {}. Current JTI: {}", tokenFamily, currentRefreshJti);
            jwtTokenStateService.invalidateFamily(tokenFamily, Instant.now().plusMillis(refreshTokenExpirationMs));
            log.error("Rejecting refresh token because it has already been used");
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_REFRESH_TOKEN, "Refresh token has already been used");
        }

        return new TokenPairDTO(nextAccessToken, nextRefreshToken);
    }

    public void invalidateToken(String token) {
        Claims claims;
        try {
            claims = extractAllClaims(token);
        } catch (ExpiredJwtException ex) {
            // Expired tokens still carry trusted signed claims and should be revocable.
            claims = ex.getClaims();
            if (claims == null) {
                throw ex;
            }
            validateStandardClaims(claims);
        }

        String tokenId = claims.getId();
        jwtTokenStateService.blacklist(tokenId, claims.getExpiration().toInstant());

        if (TOKEN_TYPE_REFRESH.equals(claims.get(CLAIM_TOKEN_TYPE, String.class))) {
            jwtTokenStateService.invalidateFamily(claims.get(CLAIM_TOKEN_FAMILY, String.class), claims.getExpiration().toInstant());
        }
    }

    public String generateAccessToken(String subject) {
        return buildToken(subject, Map.of(), TOKEN_TYPE_ACCESS, UUID.randomUUID().toString(), UUID.randomUUID().toString(), accessTokenExpirationMs);
    }

    public String extractSubject(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public String extractTokenId(String token) {
        return extractClaim(token, Claims::getId);
    }

    public String extractTokenFamily(String token) {
        return extractClaim(token, claims -> claims.get(CLAIM_TOKEN_FAMILY, String.class));
    }

    public boolean isAccessTokenValid(String token, String expectedSubject) {
        Claims claims = extractAndValidateAccessClaims(token);

        if (jwtTokenStateService.isBlacklisted(claims.getId())) {
            log.error("Access token is blacklisted. Token ID: {}", claims.getId());
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Access token has been invalidated");
        }

        String tokenFamily = claims.get(CLAIM_TOKEN_FAMILY, String.class);
        if (tokenFamily != null && jwtTokenStateService.isFamilyInvalidated(tokenFamily)) {
            log.error("Access token belongs to invalidated family {}", tokenFamily);
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Access token family has been invalidated");
        }

        if (!claims.getSubject().equals(expectedSubject)) {
            log.error("Access token subject mismatch. Expected: {}, Found: {}", expectedSubject, claims.getSubject());
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Token subject does not match expected subject");
        }

        return true;
    }

    public boolean isAccessTokenValid(String token) {
        Claims claims = extractAllClaims(token);
        return isAccessTokenValid(token, claims.getSubject());
    }

    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = extractAllClaims(token);
        return resolver.apply(claims);
    }

    private Claims extractAndValidateRefreshClaims(String token) {
        Claims claims = extractAllClaimsForTokenType(token, JwtErrorCode.INVALID_REFRESH_TOKEN, "refresh token");
        validateTokenType(claims, TOKEN_TYPE_REFRESH, JwtErrorCode.INVALID_REFRESH_TOKEN);
        return claims;
    }

    private Claims extractAndValidateAccessClaims(String token) {
        Claims claims = extractAllClaimsForTokenType(token, JwtErrorCode.INVALID_ACCESS_TOKEN, "access token");
        validateTokenType(claims, TOKEN_TYPE_ACCESS, JwtErrorCode.INVALID_ACCESS_TOKEN);
        return claims;
    }

    private Claims extractAllClaimsForTokenType(String token, JwtErrorCode errorCode, String tokenLabel) {
        try {
            return extractAllClaims(token);
        } catch (RuntimeException ex) {
            log.error("Invalid {}", tokenLabel, ex);
            throw new BrickzRuntimeException(errorCode, "Invalid token label: " + tokenLabel);
        }
    }

    private void validateTokenType(Claims claims, String expectedTokenType, JwtErrorCode errorCode) {
        String foundType = claims.get(CLAIM_TOKEN_TYPE, String.class);
        if (!expectedTokenType.equals(foundType)) {
            log.error("Unexpected token type. Expected: {}, Found: {}", expectedTokenType, foundType);
            throw new BrickzRuntimeException(
                    errorCode,
                    "Expected token type was: \"" + expectedTokenType + "\" but found: \"" + foundType + "\""
            );
        }
    }

    private String buildToken(
            String subject,
            Map<String, Object> claims,
            String tokenType,
            String tokenFamily,
            String tokenId,
            long expirationMs) {
        Date issuedAt = new Date();
        Date expiresAt = new Date(issuedAt.getTime() + expirationMs);

        Map<String, Object> finalClaims = new HashMap<>(claims);
        finalClaims.put(CLAIM_TOKEN_TYPE, tokenType);
        finalClaims.put(CLAIM_TOKEN_FAMILY, tokenFamily);

        return Jwts.builder()
                .header().keyId(activeKid).and()
                .claims(finalClaims)
                .subject(subject)
                .issuer(issuer)
                .audience().add(audience).and()
                .id(tokenId)
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .signWith(activeSigningKey, Jwts.SIG.HS256)
                .compact();
    }

    private Claims extractAllClaims(String token) {
        SecretKey verificationKey = resolveKeyForToken(token);
        long clockSkewSeconds = (allowedClockSkewMs + 999L) / 1000L;
        Claims claims = Jwts.parser()
                .verifyWith(verificationKey)
                .clockSkewSeconds(clockSkewSeconds)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        validateStandardClaims(claims);
        return claims;
    }

    private Map<String, SecretKey> parseSigningKeys(String jwtKeysConfig) {
        Map<String, SecretKey> keys = new LinkedHashMap<>();

        if (jwtKeysConfig != null && !jwtKeysConfig.isBlank()) {
            String[] entries = jwtKeysConfig.split(",");
            for (String rawEntry : entries) {
                String entry = rawEntry.trim();
                if (entry.isEmpty()) {
                    continue;
                }

                String[] parts = entry.split(":", 2);
                if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                    log.error("Invalid jwt.keys entry: '{}'. Expected format kid:base64Secret", entry);
                    throw new IllegalStateException("Invalid jwt.keys entry. Expected format kid:base64Secret");
                }
                keys.put(parts[0].trim(), toHmacKey(parts[1].trim()));
            }
        }

        if (keys.isEmpty()) {
            log.error("No JWT signing keys configured. Please set jwt.keys with at least one key in the format kid:base64Secret");
            throw new IllegalStateException("No JWT signing keys configured. Set jwt.keys (kid:base64Secret list)");
        }

        return Map.copyOf(keys);
    }

    private SecretKey resolveKeyForToken(String token) {
        String kid = extractHeaderKeyId(token);
        SecretKey key = verificationKeys.get(kid);
        if (key == null) {
            log.error("Unknown token key id: {}", kid);
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Unknown token key id");
        }
        return key;
    }

    private String extractHeaderKeyId(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                log.error("Malformed token. JWT must contain header, payload and signature sections");
                throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Malformed token");
            }

            byte[] headerBytes = Base64.getUrlDecoder().decode(parts[0]);
            String headerJson = new String(headerBytes, StandardCharsets.UTF_8);
            Matcher matcher = KID_HEADER_PATTERN.matcher(headerJson);
            if (!matcher.find()) {
                log.error("Missing token key id in JWT header");
                throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Missing token key id");
            }
            String kidValue = matcher.group(1);
            if (kidValue == null || kidValue.isBlank()) {
                log.error("Token key id is blank in JWT header");
                throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Missing token key id");
            }
            return kidValue;
        } catch (IllegalArgumentException ex) {
            log.error("Malformed token header: failed to decode base64url JWT header", ex);
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Malformed token");
        }
    }

    private void validateStandardClaims(Claims claims) {
        if (!issuer.equals(claims.getIssuer())) {
            log.error("Invalid token issuer. Expected: {}, Found: {}", issuer, claims.getIssuer());
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Invalid token issuer");
        }

        Collection<String> audiences = claims.getAudience();
        if (audiences == null || !audiences.contains(audience)) {
            log.error("Invalid token audience. Expected to contain: {}, Found: {}", audience, audiences);
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Invalid token audience");
        }

        Date issuedAt = claims.getIssuedAt();
        if (issuedAt == null) {
            log.error("Missing token issued-at claim");
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Missing token issued-at claim");
        }

        long maxIssuedAt = System.currentTimeMillis() + allowedClockSkewMs;
        if (issuedAt.getTime() > maxIssuedAt) {
            log.error("Token issued-at claim is in the future. issuedAt={}, maxAllowed={}", issuedAt.getTime(), maxIssuedAt);
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Token issued-at claim is in the future");
        }
    }

    private SecretKey toHmacKey(String base64Key) {
        try {
            byte[] keyBytes = Decoders.BASE64.decode(base64Key);
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (RuntimeException ex) {
            throw new IllegalStateException("Invalid jwt.keys secret. Expected a base64-encoded HS256-compatible key", ex);
        }
    }

    private String normalizeSameSite(String sameSitePolicy) {
        if (sameSitePolicy == null) {
            return "None";
        }
        String normalized = sameSitePolicy.trim();
        if (normalized.equalsIgnoreCase("none")) {
            return "None";
        }
        if (normalized.equalsIgnoreCase("lax")) {
            return "Lax";
        }
        if (normalized.equalsIgnoreCase("strict")) {
            return "Strict";
        }
        throw new IllegalStateException("Unsupported refresh cookie SameSite policy: " + sameSitePolicy);
    }

    private void ensureAccountIsAccessible(Boolean enabled, Boolean expired, Boolean locked) {
        if (Boolean.FALSE.equals(enabled)) {
            throw new BrickzRuntimeException(AccountAccessibilityErrorCode.ACCOUNT_NOT_ENABLED, "Account is not enabled.");
        }
        if (Boolean.TRUE.equals(expired)) {
            throw new BrickzRuntimeException(AccountAccessibilityErrorCode.ACCOUNT_EXPIRED, "Account is expired.");
        }
        if (Boolean.TRUE.equals(locked)) {
            throw new BrickzRuntimeException(AccountAccessibilityErrorCode.ACCOUNT_LOCKED, "Account is locked.");
        }
    }

    @Transactional
    public TokenPairDTO refreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BrickzRuntimeException(
                    JwtErrorCode.INVALID_REFRESH_TOKEN,
                    "Refresh token is required"
            );
        }
        return refreshTokenPair(refreshToken);
    }


}
