package com.symplifica.dashboard.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cache configuration for the caches used by {@code NominatimClient}:
 * "geolocation" (city → coordinates) and "city-suggestions" (autocomplete
 * query → suggestion list, so retyping/backspacing over the same partial
 * query while a user pauses doesn't re-hit Nominatim).
 * <p>
 * A simple in-memory {@link ConcurrentMapCacheManager} is used rather than Redis:
 * city-to-coordinates lookups are effectively static data, the dataset is small,
 * and this is a single-instance deployment for this exercise. Should the app
 * later run across multiple instances, this bean can be swapped for a
 * Redis-backed {@code CacheManager} without touching any calling code, since
 * consumers only depend on Spring's {@code @Cacheable} abstraction.
 */
@Configuration
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("geolocation", "city-suggestions");
    }
}
