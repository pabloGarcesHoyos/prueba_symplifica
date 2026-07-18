package com.symplifica.dashboard.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Spring Security 6 style: a {@link SecurityFilterChain} {@code @Bean}, not
 * the deprecated {@code WebSecurityConfigurerAdapter}.
 * <p>
 * This project has no Actuator dependency, so there are no
 * {@code /actuator/**} endpoints to decide about — every route this API
 * actually exposes lives under {@code /api/**}.
 * <p>
 * {@code @EnableMethodSecurity} turns on {@code @PreAuthorize} — used on
 * {@code UserServiceImpl}'s user-management methods (create/list/delete).
 * Every authenticated user has {@code ROLE_ADMIN} today (the only role that
 * exists), so this doesn't change behavior yet — but it makes the intended
 * restriction explicit in code rather than a comment, and means adding a
 * second, non-admin role later needs zero changes to this security wiring.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtService jwtService;
    private final CorsConfigurationSource corsConfigurationSource;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
            JwtService jwtService,
            CorsConfigurationSource corsConfigurationSource,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler) {
        this.jwtService = jwtService;
        this.corsConfigurationSource = corsConfigurationSource;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.cors(cors -> cors.configurationSource(corsConfigurationSource))
                // Stateless JWT-in-header API consumed by a SPA: there's no
                // server-side session and no cookie carrying credentials, so
                // there's no CSRF token to steal or forge in the first place.
                // Disabling CSRF here is the standard, correct choice for this
                // architecture — not an oversight.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Only /api/auth/login is public — /api/auth/me and
                        // /api/auth/usuarios/** (added alongside user profile/
                        // management) require a valid JWT like everything else.
                        .requestMatchers(AuthController.LOGIN_PATH)
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
