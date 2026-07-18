package com.symplifica.dashboard.geolocation;

import com.symplifica.dashboard.geolocation.dto.NominatimPlace;
import com.symplifica.dashboard.geolocation.dto.NominatimSearchResults;
import com.symplifica.dashboard.geolocation.exception.GeolocationServiceException;
import java.net.URI;
import java.util.List;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;

/**
 * {@link GeolocationClient} implementation backed by the OpenStreetMap Nominatim
 * search API, queried by city name and requesting an XML response, which is
 * parsed via JAXB. See {@link NominatimXmlParser} for the parsing step and
 * {@link com.symplifica.dashboard.config.RestClientConfig} for HTTP wiring.
 * <p>
 * Results are cached (see {@link com.symplifica.dashboard.config.CacheConfig})
 * keyed by city, since Nominatim's usage policy caps anonymous usage at roughly
 * one request per second and city-to-coordinates lookups are effectively static.
 * <p>
 * The search is additionally scoped by {@code countrycodes} (from
 * {@link NominatimProperties#countryCodes()}) to avoid ambiguity between
 * homonymous cities in different countries (e.g. "Bogota" resolving to a place
 * in the US instead of Colombia). See the README for details.
 */
@Service
class NominatimClient implements GeolocationClient {

    private static final Logger log = LoggerFactory.getLogger(NominatimClient.class);
    private static final int MIN_SUGGESTION_QUERY_LENGTH = 3;

    private final RestClient nominatimRestClient;
    private final NominatimXmlParser xmlParser;
    private final NominatimProperties properties;

    NominatimClient(RestClient nominatimRestClient, NominatimXmlParser xmlParser, NominatimProperties properties) {
        this.nominatimRestClient = nominatimRestClient;
        this.xmlParser = xmlParser;
        this.properties = properties;
    }

    @Override
    @Cacheable(cacheNames = "geolocation", key = "#city.toLowerCase()")
    public GeolocationCoordinates findByCity(String city) {
        validateCity(city);
        String rawXml = fetchStructuredSearchXml(city);
        NominatimSearchResults results = xmlParser.parse(rawXml);
        return toCoordinates(city, results);
    }

    /**
     * Uses the free-text {@code q=} parameter, not the structured {@code city=}
     * one used by {@link #findByCity}: verified against the real API that
     * {@code city=} only matches complete/near-complete administrative names
     * (no results at all for a partial query like "Bogo"), while {@code q=}
     * does the fuzzy/partial matching an autocomplete-while-typing UI needs.
     */
    @Override
    @Cacheable(cacheNames = "city-suggestions", key = "#query.toLowerCase()")
    public List<CitySuggestion> suggestCities(String query) {
        if (query == null || query.trim().length() < MIN_SUGGESTION_QUERY_LENGTH) {
            return List.of();
        }
        try {
            String rawXml = fetchFreeTextSearchXml(query.trim());
            NominatimSearchResults results = xmlParser.parse(rawXml);
            return results.getPlaces().stream()
                    .filter(NominatimClient::isAdministrativeBoundary)
                    .map(NominatimClient::toSuggestion)
                    .filter(suggestion -> suggestion.city() != null)
                    .toList();
        } catch (GeolocationServiceException ex) {
            log.warn("Could not fetch city suggestions for query '{}': {}", query, ex.getMessage());
            return List.of();
        }
    }

    private void validateCity(String city) {
        if (city == null || city.isBlank()) {
            throw new GeolocationServiceException("City must not be null or blank");
        }
    }

    private String fetchStructuredSearchXml(String city) {
        return fetchXml(uriBuilder -> {
            uriBuilder.path("/search").queryParam("city", city).queryParam("format", "xml");
            applyCountryFilter(uriBuilder);
            return uriBuilder.build();
        }, city);
    }

    private String fetchFreeTextSearchXml(String query) {
        return fetchXml(uriBuilder -> {
            uriBuilder.path("/search")
                    .queryParam("q", query)
                    .queryParam("format", "xml")
                    .queryParam("addressdetails", "1")
                    .queryParam("limit", "5");
            applyCountryFilter(uriBuilder);
            return uriBuilder.build();
        }, query);
    }

    private void applyCountryFilter(UriBuilder uriBuilder) {
        if (properties.countryCodes() != null && !properties.countryCodes().isBlank()) {
            uriBuilder.queryParam("countrycodes", properties.countryCodes());
        }
    }

    private String fetchXml(Function<UriBuilder, URI> uriFunction, String context) {
        try {
            return nominatimRestClient.get()
                    .uri(uriFunction::apply)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException ex) {
            log.error("Failed to reach Nominatim for '{}': {}", context, ex.getMessage());
            throw new GeolocationServiceException("Unable to reach the geolocation provider for: " + context, ex);
        }
    }

    private GeolocationCoordinates toCoordinates(String city, NominatimSearchResults results) {
        if (results == null || results.getPlaces().isEmpty()) {
            log.warn("Nominatim returned no results for city '{}'", city);
            throw new GeolocationServiceException("No se encontraron coordenadas para la ciudad: " + city);
        }
        NominatimPlace place = results.getPlaces().get(0);
        return new GeolocationCoordinates(place.getLat(), place.getLon(), place.getDisplayName());
    }

    /**
     * Restricts suggestions to places that ARE an administrative area
     * ({@code class="boundary" type="administrative"} — cities, towns,
     * villages, municipalities) rather than a business or point of interest
     * that merely happens to be located inside one (e.g. a specific shop or
     * research institute, which Nominatim's free-text search otherwise
     * happily returns and which would be a confusing "city" suggestion).
     */
    private static boolean isAdministrativeBoundary(NominatimPlace place) {
        return "boundary".equals(place.getPlaceClass()) && "administrative".equals(place.getPlaceType());
    }

    /**
     * Normalizes the short city name in this fallback order: {@code city} →
     * {@code town} → {@code village} → {@code municipality} → the first
     * segment of {@code display_name} before its first comma. Nominatim uses
     * different address tags depending on the settlement's size/type (a
     * metropolis gets {@code <city>}, a smaller settlement often only gets
     * {@code <town>} or {@code <village>} — verified against the real API,
     * see the README), so no single tag is reliably present across all
     * results.
     */
    private static CitySuggestion toSuggestion(NominatimPlace place) {
        String city = firstNonBlank(place.getCity(), place.getTown(), place.getVillage(), place.getMunicipality(),
                firstDisplayNameSegment(place.getDisplayName()));
        return new CitySuggestion(city, place.getDisplayName(), place.getLat(), place.getLon());
    }

    private static String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate;
            }
        }
        return null;
    }

    private static String firstDisplayNameSegment(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return null;
        }
        int commaIndex = displayName.indexOf(',');
        return commaIndex > 0 ? displayName.substring(0, commaIndex).trim() : displayName.trim();
    }
}
