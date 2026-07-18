package com.symplifica.dashboard.geolocation;

import com.symplifica.dashboard.geolocation.dto.NominatimSearchResults;
import com.symplifica.dashboard.geolocation.exception.GeolocationServiceException;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import java.io.StringReader;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import org.springframework.stereotype.Component;

/**
 * Parses Nominatim's raw XML response into {@link NominatimSearchResults}.
 * <p>
 * Kept as its own class, separate from {@link NominatimClient}, so that HTTP
 * concerns and XML-parsing concerns each have a single responsibility and can be
 * tested independently.
 * <p>
 * The underlying {@link XMLInputFactory} is configured to reject external
 * entities and DTDs, since JAXB's default {@code Unmarshaller.unmarshal(Reader)}
 * is otherwise vulnerable to XXE injection when fed untrusted XML from a
 * third-party HTTP response.
 */
@Component
class NominatimXmlParser {

    private final JAXBContext jaxbContext;

    NominatimXmlParser() {
        try {
            this.jaxbContext = JAXBContext.newInstance(NominatimSearchResults.class);
        } catch (JAXBException e) {
            throw new IllegalStateException("Failed to initialize JAXB context for Nominatim XML parsing", e);
        }
    }

    NominatimSearchResults parse(String xml) {
        try {
            XMLStreamReader xmlStreamReader = secureXmlInputFactory().createXMLStreamReader(new StringReader(xml));
            Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
            return (NominatimSearchResults) unmarshaller.unmarshal(xmlStreamReader);
        } catch (JAXBException | XMLStreamException | RuntimeException e) {
            // RuntimeException is caught too: this XML is third-party, untrusted input, and
            // JAXB can throw unchecked exceptions (e.g. NumberFormatException) while converting
            // malformed attribute values such as a non-numeric lat/lon.
            throw new GeolocationServiceException("Failed to parse geolocation provider response", e);
        }
    }

    private XMLInputFactory secureXmlInputFactory() {
        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        return factory;
    }
}
