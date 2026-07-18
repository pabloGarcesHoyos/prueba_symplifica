package com.symplifica.dashboard.geolocation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.symplifica.dashboard.geolocation.dto.NominatimPlace;
import com.symplifica.dashboard.geolocation.dto.NominatimSearchResults;
import com.symplifica.dashboard.geolocation.exception.GeolocationServiceException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

/**
 * Verifies JAXB parsing of raw Nominatim XML in isolation, with no HTTP layer
 * involved. Complements {@link NominatimClientTest}, which mocks the HTTP call.
 */
class NominatimXmlParserTest {

    private final NominatimXmlParser parser = new NominatimXmlParser();

    @Test
    void parsesSingleResultFixtureIntoAllFields() throws IOException {
        String xml = loadFixture("xml/nominatim-response-single-result.xml");

        NominatimSearchResults results = parser.parse(xml);

        assertThat(results.getPlaces()).hasSize(1);
        NominatimPlace place = results.getPlaces().get(0);
        assertThat(place.getPlaceId()).isEqualTo("123456");
        assertThat(place.getLat()).isEqualTo(4.6533740);
        assertThat(place.getLon()).isEqualTo(-74.0836100);
        assertThat(place.getDisplayName()).isEqualTo("Bogotá, Bogota, Colombia");
    }

    @Test
    void parsesAddressDetailsIntoStructuredFields() throws IOException {
        String xml = loadFixture("xml/nominatim-suggestions-response.xml");

        NominatimSearchResults results = parser.parse(xml);

        assertThat(results.getPlaces()).hasSize(3);
        NominatimPlace bogota = results.getPlaces().get(0);
        assertThat(bogota.getPlaceClass()).isEqualTo("boundary");
        assertThat(bogota.getPlaceType()).isEqualTo("administrative");
        assertThat(bogota.getCity()).isEqualTo("Bogotá");
        assertThat(bogota.getTown()).isNull();
        assertThat(bogota.getCountry()).isEqualTo("Colombia");

        NominatimPlace guatape = results.getPlaces().get(1);
        assertThat(guatape.getCity()).isNull();
        assertThat(guatape.getTown()).isEqualTo("Guatapé");
    }

    @Test
    void parsesEmptyResultsFixtureIntoNoPlaces() throws IOException {
        String xml = loadFixture("xml/nominatim-response-empty.xml");

        NominatimSearchResults results = parser.parse(xml);

        assertThat(results.getPlaces()).isEmpty();
    }

    @Test
    void malformedXmlThrowsGeolocationServiceException() {
        assertThatThrownBy(() -> parser.parse("<searchresults><place lat=\"not-closed\"></searchresults"))
                .isInstanceOf(GeolocationServiceException.class);
    }

    /**
     * Nominatim's XML is third-party input over HTTP; this proves the parser
     * doesn't resolve external entities. The DOCTYPE alone is rejected because
     * {@code XMLInputFactory.SUPPORT_DTD} is disabled (see
     * {@link NominatimXmlParser#secureXmlInputFactory}), so the attempted file
     * read never happens — and, just as importantly, the secret file's content
     * never ends up surfaced anywhere in the resulting exception.
     */
    @Test
    void xxePayloadIsRejectedAndSecretFileContentNeverLeaks(@TempDir Path tempDir) throws IOException {
        Path secretFile = tempDir.resolve("secret.txt");
        String secretContent = "xxe-canary-should-never-appear-in-output";
        Files.writeString(secretFile, secretContent);
        String xxePayload = "<?xml version=\"1.0\"?>"
                + "<!DOCTYPE searchresults [<!ENTITY xxe SYSTEM \"file://" + secretFile.toAbsolutePath() + "\">]>"
                + "<searchresults><place place_id=\"1\" lat=\"1.0\" lon=\"1.0\" display_name=\"&xxe;\"/></searchresults>";

        assertThatThrownBy(() -> parser.parse(xxePayload))
                .isInstanceOf(GeolocationServiceException.class)
                .satisfies(ex -> assertThat(rootCauseChainAsString(ex)).doesNotContain(secretContent));
    }

    private String rootCauseChainAsString(Throwable ex) {
        StringBuilder chain = new StringBuilder();
        for (Throwable current = ex; current != null; current = current.getCause()) {
            chain.append(current).append(String.valueOf(current.getMessage()));
        }
        return chain.toString();
    }

    private String loadFixture(String classpathLocation) throws IOException {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
    }
}
