package com.jilet.brickz.gateway.component.security.filter;

import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.exception.code.JwtErrorCode;
import com.jilet.brickz.gateway.service.security.AccountService;
import com.jilet.brickz.gateway.service.security.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Log4j2
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private static final Set<String> SKIP_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/logout",
            "/api/auth/csrf",
            "/api/account/register",
            "/api/account/activate"
    );

    private final JwtService jwtService;
    private final AccountService accountService;

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        return SKIP_PATHS.contains(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String authorizationHeader = request.getHeader(AUTHORIZATION_HEADER);

        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(BEARER_PREFIX.length());

        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String username = jwtService.extractSubject(token);
            if (username == null || !jwtService.isAccessTokenValid(token, username)) {
                SecurityContextHolder.clearContext();
                log.error("Invalid JWT token for user: {}", username);
                throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Invalid JWT token");
            }

            UserDetails userDetails = accountService.loadUserByUsername(username);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (ExpiredJwtException ex) {
            SecurityContextHolder.clearContext();
            log.error("JWT token has expired: ", ex);
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Token has expired");
        } catch (BrickzRuntimeException ex) {
            SecurityContextHolder.clearContext();
            log.error("JWT authentication error: ", ex);
            throw ex;
        } catch (JwtException ex) {
            SecurityContextHolder.clearContext();
            log.error("JWT processing error: ", ex);
            throw new BrickzRuntimeException(JwtErrorCode.INVALID_ACCESS_TOKEN, "Invalid JWT token");
        }

        filterChain.doFilter(request, response);
    }
}

