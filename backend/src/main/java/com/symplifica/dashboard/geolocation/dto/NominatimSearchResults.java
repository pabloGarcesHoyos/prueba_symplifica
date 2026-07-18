package com.symplifica.dashboard.geolocation.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.ArrayList;
import java.util.List;

/**
 * Root element of Nominatim's XML search response ({@code <searchresults>}),
 * containing zero or more {@code <place>} elements.
 */
@XmlRootElement(name = "searchresults")
@XmlAccessorType(XmlAccessType.FIELD)
public class NominatimSearchResults {

    @XmlElement(name = "place")
    private List<NominatimPlace> places = new ArrayList<>();

    public NominatimSearchResults() {
        // required by JAXB
    }

    public List<NominatimPlace> getPlaces() {
        return places;
    }
}
