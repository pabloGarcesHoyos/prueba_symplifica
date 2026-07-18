package com.symplifica.dashboard.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * A small set of baseline, uncontroversial security response headers. This is
 * NOT a substitute for authentication/authorization (that's the separate,
 * optional JWT step) — it's cheap defense-in-depth that needs no new
 * dependency, since {@code OncePerRequestFilter} already ships with
 * {@code spring-boot-starter-web}. Pulling in {@code spring-boot-starter-security}
 * just for these headers would add a login form, a default filter chain, and
 * a security context to reason about — not worth it at this stage without JWT.
 */
@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
        filterChain.doFilter(request, response);
    }
}
