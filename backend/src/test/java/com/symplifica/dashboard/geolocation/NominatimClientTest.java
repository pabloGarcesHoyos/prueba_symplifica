package com.symplifica.dashboard.geolocation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.symplifica.dashboard.geolocation.exception.GeolocationServiceException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestClient;

/**
 * Unit tests for {@link NominatimClient}. The HTTP layer is fully mocked with
 * {@link MockRestServiceServer} — no network calls are made and no real
 * PostgreSQL/Spring context is required, so this test suite runs anywhere,
 * including CI without internet access.
 */
class NominatimClientTest {

    private static final String TEST_USER_AGENT = "Symplifica-Dashboard-Test/1.0 (test@symplifica.com)";
    // Nominatim's real responses declare UTF-8; the charset must be explicit here too,
    // otherwise MockRestServiceServer serializes the body with the platform default charset
    // and non-ASCII display names (e.g. "Bogotá") get mangled on the way back out.
    private static final MediaType XML_UTF8 = new MediaType("application", "xml", StandardCharsets.UTF_8);

    private MockRestServiceServer mockServer;
    private RestClient.Builder restClientBuilder;
    private NominatimClient nominatimClient;

    @BeforeEach
    void setUp() {
        restClientBuilder = RestClient.builder()
                .baseUrl("https://nominatim.test.invalid")
                .defaultHeader(HttpHeaders.USER_AGENT, TEST_USER_AGENT);

        mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();

        RestClient restClient = restClientBuilder.build();
        nominatimClient = new NominatimClient(restClient, new NominatimXmlParser(), propertiesWithCountryCodes("co"));
    }

    @Test
    void findByCity_happyPath_mapsFirstResultToCoordinates() throws IOException {
        String responseXml = loadFixture("xml/nominatim-response-single-result.xml");
        mockServer.expect(requestTo(containsString("/search")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.USER_AGENT, TEST_USER_AGENT))
                .andRespond(withSuccess(responseXml, XML_UTF8));

        GeolocationCoordinates result = nominatimClient.findByCity("Bogota");

        assertThat(result.latitude()).isEqualTo(4.6533740);
        assertThat(result.longitude()).isEqualTo(-74.0836100);
        assertThat(result.displayName()).isEqualTo("Bogotá, Bogota, Colombia");
        mockServer.verify();
    }

    @Test
    void findByCity_restrictsSearchToConfiguredCountryCodes() throws IOException {
        String responseXml = loadFixture("xml/nominatim-response-single-result.xml");
        mockServer.expect(requestTo(containsString("countrycodes=co")))
                .andRespond(withSuccess(responseXml, XML_UTF8));

        nominatimClient.findByCity("Bogota");

        mockServer.verify();
    }

    @Test
    void findByCity_blankCountryCodes_omitsCountryFilter() throws IOException {
        RestClient restClient = restClientBuilder.build();
        NominatimClient clientWithoutCountryFilter =
                new NominatimClient(restClient, new NominatimXmlParser(), propertiesWithCountryCodes(""));

        String responseXml = loadFixture("xml/nominatim-response-single-result.xml");
        mockServer.expect(requestTo(org.hamcrest.Matchers.not(containsString("countrycodes"))))
                .andRespond(withSuccess(responseXml, XML_UTF8));

        clientWithoutCountryFilter.findByCity("Bogota");

        mockServer.verify();
    }

    @Test
    void findByCity_emptyResults_throwsGeolocationServiceException() throws IOException {
        String responseXml = loadFixture("xml/nominatim-response-empty.xml");
        mockServer.expect(requestTo(containsString("/search")))
                .andRespond(withSuccess(responseXml, XML_UTF8));

        assertThatThrownBy(() -> nominatimClient.findByCity("CiudadInexistenteXYZ"))
                .isInstanceOf(GeolocationServiceException.class)
                .hasMessageContaining("CiudadInexistenteXYZ");
    }

    @Test
    void findByCity_httpServerError_wrapsIntoGeolocationServiceException() {
        mockServer.expect(requestTo(containsString("/search")))
                .andRespond(withServerError());

        assertThatThrownBy(() -> nominatimClient.findByCity("Bogota"))
                .isInstanceOf(GeolocationServiceException.class)
                .hasCauseInstanceOf(org.springframework.web.client.RestClientException.class);
    }

    @Test
    void findByCity_blankCity_throwsWithoutCallingHttp() {
        assertThatThrownBy(() -> nominatimClient.findByCity("   "))
                .isInstanceOf(GeolocationServiceException.class);

        mockServer.verify();
    }

    @Test
    void findByCity_nullCity_throwsWithoutCallingHttp() {
        assertThatThrownBy(() -> nominatimClient.findByCity(null))
                .isInstanceOf(GeolocationServiceException.class);

        mockServer.verify();
    }

    @Test
    void suggestCities_happyPath_filtersToAdministrativeBoundariesAndNormalizesCityName() throws IOException {
        String responseXml = loadFixture("xml/nominatim-suggestions-response.xml");
        mockServer.expect(requestTo(containsString("q=Bog")))
                .andExpect(requestTo(containsString("addressdetails=1")))
                .andExpect(requestTo(containsString("limit=5")))
                .andRespond(withSuccess(responseXml, XML_UTF8));

        List<CitySuggestion> suggestions = nominatimClient.suggestCities("Bog");

        // Only 2 of the 3 fixture places are class=boundary/type=administrative;
        // the amenity (research institute) must be filtered out.
        assertThat(suggestions).hasSize(2);
        assertThat(suggestions.get(0).city()).isEqualTo("Bogotá"); // from <city>
        assertThat(suggestions.get(0).displayName()).contains("Distrito Capital");
        assertThat(suggestions.get(1).city()).isEqualTo("Guatapé"); // from <town> fallback, no <city>
        mockServer.verify();
    }

    @Test
    void suggestCities_queryShorterThanMinimum_returnsEmptyWithoutCallingHttp() {
        assertThat(nominatimClient.suggestCities("Bo")).isEmpty();
        assertThat(nominatimClient.suggestCities("")).isEmpty();
        assertThat(nominatimClient.suggestCities(null)).isEmpty();
        mockServer.verify();
    }

    @Test
    void suggestCities_nominatimFails_returnsEmptyListInsteadOfThrowing() {
        mockServer.expect(requestTo(containsString("/search")))
                .andRespond(withServerError());

        List<CitySuggestion> suggestions = nominatimClient.suggestCities("Bogota");

        assertThat(suggestions).isEmpty();
    }

    private String loadFixture(String classpathLocation) throws IOException {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
    }

    private NominatimProperties propertiesWithCountryCodes(String countryCodes) {
        return new NominatimProperties(
                "https://nominatim.test.invalid", TEST_USER_AGENT, 2000L, 2000L, countryCodes);
    }
}
