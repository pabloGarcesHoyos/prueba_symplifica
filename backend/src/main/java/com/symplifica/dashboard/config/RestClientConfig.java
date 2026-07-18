package com.symplifica.dashboard.config;

import com.symplifica.dashboard.geolocation.NominatimProperties;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * HTTP client wiring for outbound integrations.
 * <p>
 * {@link RestClient} (Spring Framework 6) is used instead of {@code RestTemplate},
 * which has been in maintenance mode since Spring 5.0. {@code RestClient} offers
 * the same synchronous, imperative style the rest of this codebase uses, with a
 * more modern, fluent API and no need to pull in WebFlux.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient nominatimRestClient(NominatimProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(properties.connectTimeoutMs()));
        requestFactory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));

        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                // Nominatim's usage policy blocks requests with missing or generic User-Agent headers.
                .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent())
                .requestFactory(requestFactory)
                .build();
    }
}
