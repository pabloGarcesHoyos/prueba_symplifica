package com.symplifica.dashboard.geolocation;

import com.symplifica.dashboard.geolocation.exception.GeolocationServiceException;
import java.util.List;

/**
 * Provider-agnostic contract for resolving/suggesting cities.
 * <p>
 * The rest of the system (e.g. the benefit/employee modules) must depend on
 * this interface, never on a concrete provider implementation such as
 * {@link NominatimClient}. This keeps the door open to swapping providers, mocking
 * in tests, or extracting this logic into an independent microservice without
 * touching any client code (Dependency Inversion Principle).
 * <p>
 * {@code suggestCities} lives on this same interface rather than a separate
 * one: both methods are the same architectural capability (querying the
 * geolocation provider), and splitting them would mean two ports for one
 * external integration. Note their failure contracts differ deliberately —
 * see each method's Javadoc — because they back different kinds of callers
 * (a background enrichment step vs. a live-typing autocomplete UI).
 */
public interface GeolocationClient {

    /**
     * Resolves coordinates for the given city.
     *
     * @param city city name to search for; must not be null or blank
     * @return the resolved coordinates
     * @throws GeolocationServiceException if the city is invalid, no results are
     *                                      found, the provider is unreachable, or
     *                                      the response cannot be parsed
     */
    GeolocationCoordinates findByCity(String city);

    /**
     * Suggests cities matching a partial query, for a live-typing autocomplete.
     * Never throws — an empty list is returned for a too-short query, an
     * unreachable provider, or genuinely no matches. A transient failure here
     * should degrade to "no suggestions right now", never surface as an error
     * to someone who's mid-keystroke.
     *
     * @param query free-text partial city name
     * @return up to a handful of suggestions, possibly empty; never null
     */
    List<CitySuggestion> suggestCities(String query);
}
