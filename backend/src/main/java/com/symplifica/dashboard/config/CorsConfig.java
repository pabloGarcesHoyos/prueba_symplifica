package com.symplifica.dashboard.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Exposes a {@link CorsConfigurationSource} bean rather than a
 * {@code WebMvcConfigurer}: Spring Security's filter chain runs before MVC
 * and needs to know the CORS policy itself (in particular, to let an
 * {@code OPTIONS} preflight through without requiring a JWT) — see
 * {@code SecurityConfig#securityFilterChain}, which wires this bean in via
 * {@code http.cors(cors -> cors.configurationSource(...))}.
 * <p>
 * The allowed origin is externalized (never hardcoded) and defaults to
 * Vite's default dev port, {@code http://localhost:5173}. Only {@code /api/**}
 * is opened, only to this one explicit origin — never {@code "*"}, which
 * would be actively dangerous now that requests carry a JWT in the
 * {@code Authorization} header.
 */
@Configuration
public class CorsConfig {

    private final String allowedOrigin;

    public CorsConfig(@Value("${symplifica.cors.allowed-origin:http://localhost:5173}") String allowedOrigin) {
        this.allowedOrigin = allowedOrigin;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(allowedOrigin));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
