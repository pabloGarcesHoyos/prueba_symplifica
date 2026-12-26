package com.symplifica.dashboard.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;

/**
 * Externalized JWT configuration, bound from {@code symplifica.jwt.*}.
 * {@code secret} has no default: the application refuses to start without a
 * {@code JWT_SECRET} long enough for HS256, instead of signing tokens with a
 * value published in the repository.
 */
@ConfigurationProperties(prefix = "symplifica.jwt")
public record JwtProperties(String secret, long expirationMs) {

    private static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException(
                    "JWT_SECRET is required and must have at least 32 characters. "
                            + "Generate one with: openssl rand -base64 48");
        }
    }
}
