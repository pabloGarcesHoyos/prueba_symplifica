package com.symplifica.dashboard.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.symplifica.dashboard.exception.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * Runs whenever an unauthenticated request hits an endpoint that requires
 * authentication. Reuses {@link GlobalExceptionHandler.ErrorResponse} so
 * every error the API returns — auth-related or not — has the same JSON
 * shape, instead of falling back to Spring Security's default HTML/plain
 * "Unauthorized" page.
 */
@Component
class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        // Writing JSON manually here (outside Spring MVC's message conversion,
        // which normally defaults to UTF-8 on its own) means the response
        // character encoding must be set explicitly — otherwise
        // response.getWriter() falls back to ISO-8859-1 per the Servlet spec
        // default, mangling any non-ASCII character (e.g. "sesión" -> "sesi?n").
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        var body = new GlobalExceptionHandler.ErrorResponse(
                HttpStatus.UNAUTHORIZED.value(), "No autenticado. Inicia sesión para continuar.", Instant.now());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
