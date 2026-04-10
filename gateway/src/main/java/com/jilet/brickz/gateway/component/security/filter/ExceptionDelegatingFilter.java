package com.jilet.brickz.gateway.component.security.filter;

import com.jilet.brickz.exception.core.BrickzRuntimeException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.log4j.Log4j2;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;

/**
 * Catches application-level exceptions thrown by downstream filters (e.g. {@link BrickzRuntimeException}
 * from {@link JwtAuthenticationFilter}) and delegates them to the Spring MVC
 * {@link HandlerExceptionResolver} so that {@code @RestControllerAdvice} handlers can produce
 * a proper JSON error response.
 * <p>
 * Spring Security exceptions ({@link AccessDeniedException}, {@link AuthenticationException}) are
 * explicitly re-thrown so that Spring Security's own
 * {@link org.springframework.security.web.access.AccessDeniedHandler AccessDeniedHandler} and
 * {@link org.springframework.security.web.AuthenticationEntryPoint AuthenticationEntryPoint}
 * can handle them as intended.
 */
@Log4j2
@Component
public class ExceptionDelegatingFilter extends OncePerRequestFilter {

    private final HandlerExceptionResolver resolver;

    public ExceptionDelegatingFilter(@Qualifier("handlerExceptionResolver") final HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } catch (AccessDeniedException | AuthenticationException ex) {
            // Let Spring Security's own handlers deal with security exceptions.
            throw ex;
        } catch (BrickzRuntimeException ex) {
            // Application-level exception from a downstream filter — delegate to @RestControllerAdvice.
            resolver.resolveException(request, response, null, ex);
        } catch (Exception ex) {
            // Unexpected exception: log and delegate, but guard against resolver failure.
            log.error("Unexpected exception in filter chain: ", ex);
            if (response.isCommitted()) {
                log.warn("Response already committed — cannot delegate exception to resolver");
                return;
            }
            resolver.resolveException(request, response, null, ex);
        }
    }
}
