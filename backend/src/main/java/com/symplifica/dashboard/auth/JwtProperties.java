package com.symplifica.dashboard.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized JWT configuration, bound from {@code symplifica.jwt.*}.
 * {@code secret} is never hardcoded in Java — see application.yml for the
 * dev-only default and the README for why that default must never be reused
 * in a real deployment.
 */
@ConfigurationProperties(prefix = "symplifica.jwt")
public record JwtProperties(String secret, long expirationMs) {
}
