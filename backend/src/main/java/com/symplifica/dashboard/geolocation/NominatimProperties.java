package com.symplifica.dashboard.geolocation;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized configuration for the Nominatim provider, bound from
 * {@code symplifica.nominatim.*} in application.yml. Nothing about the provider
 * (URL, User-Agent, timeouts) is hardcoded in Java code.
 */
@ConfigurationProperties(prefix = "symplifica.nominatim")
public record NominatimProperties(
        String baseUrl,
        String userAgent,
        long connectTimeoutMs,
        long readTimeoutMs,
        String countryCodes) {
}
