package com.symplifica.dashboard.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Extracts and validates the {@code Authorization: Bearer <token>} header. A
 * missing, malformed, expired, or forged token is simply not authenticated —
 * this filter never throws or short-circuits the chain itself; it always
 * calls {@code filterChain.doFilter(...)} and lets Spring Security's
 * {@code authorizeHttpRequests} rule (backed by {@link RestAuthenticationEntryPoint})
 * turn "no authentication" into a clean {@code 401} for any endpoint that
 * requires one. That's what keeps this filter from ever producing an
 * uncontrolled 500.
 * <p>
 * Registered as an explicit {@code @Bean} in {@link SecurityConfig} and
 * wired into the security filter chain there — deliberately NOT a
 * {@code @Component}, so it isn't also auto-registered as a generic Servlet
 * filter outside Spring Security's chain (which would run it twice, in the
 * wrong order relative to CORS/authorization).
 */
class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        extractToken(request).flatMap(jwtService::validateToken).ifPresent(principal -> authenticate(request, principal));
        filterChain.doFilter(request, response);
    }

    private Optional<String> extractToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return Optional.empty();
        }
        return Optional.of(header.substring(BEARER_PREFIX.length()));
    }

    private void authenticate(HttpServletRequest request, JwtService.AuthenticatedPrincipal principal) {
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + principal.role().name()));
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(principal.username(), null, authorities);
        ((UsernamePasswordAuthenticationToken) authentication)
                .setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
