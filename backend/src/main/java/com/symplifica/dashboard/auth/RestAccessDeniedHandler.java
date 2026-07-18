package com.symplifica.dashboard.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.symplifica.dashboard.exception.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Runs when an authenticated principal is rejected by an authorization rule
 * (as opposed to {@link RestAuthenticationEntryPoint}, which runs when
 * there's no valid authentication at all). This project currently has a
 * single role ({@link Role#ADMIN}) with uniform access to every business
 * endpoint, so this path isn't reachable today — it's wired up so adding a
 * second, more restricted role later doesn't require touching the security
 * error-handling plumbing, only the {@code authorizeHttpRequests} rules.
 */
@Component
class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException)
            throws IOException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        // See RestAuthenticationEntryPoint#commence for why this is required.
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        var body = new GlobalExceptionHandler.ErrorResponse(
                HttpStatus.FORBIDDEN.value(), "No tienes permisos para realizar esta acción.", Instant.now());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
