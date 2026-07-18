package com.symplifica.dashboard.geolocation.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;

/**
 * Raw mapping of a single {@code <place>} element from Nominatim's XML search
 * response. Provider-specific on purpose — never leaves the geolocation module.
 * <p>
 * With {@code addressdetails=1}, Nominatim emits the structured address parts
 * ({@code <city>}, {@code <town>}, {@code <village>}, {@code <municipality>},
 * {@code <state>}, {@code <country>}, ...) as direct child elements of
 * {@code <place>} — NOT nested inside an {@code <addressparts>} wrapper, as
 * might be assumed from the JSON API's shape. Verified against the real API
 * (not just documentation) before writing this mapping — see the README.
 */
@XmlAccessorType(XmlAccessType.FIELD)
public class NominatimPlace {

    @XmlAttribute(name = "place_id")
    private String placeId;

    @XmlAttribute(name = "lat")
    private Double lat;

    @XmlAttribute(name = "lon")
    private Double lon;

    @XmlAttribute(name = "display_name")
    private String displayName;

    @XmlAttribute(name = "class")
    private String placeClass;

    @XmlAttribute(name = "type")
    private String placeType;

    @XmlElement(name = "city")
    private String city;

    @XmlElement(name = "town")
    private String town;

    @XmlElement(name = "village")
    private String village;

    @XmlElement(name = "municipality")
    private String municipality;

    @XmlElement(name = "state")
    private String state;

    @XmlElement(name = "country")
    private String country;

    public NominatimPlace() {
        // required by JAXB
    }

    public String getPlaceId() {
        return placeId;
    }

    public Double getLat() {
        return lat;
    }

    public Double getLon() {
        return lon;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPlaceClass() {
        return placeClass;
    }

    public String getPlaceType() {
        return placeType;
    }

    public String getCity() {
        return city;
    }

    public String getTown() {
        return town;
    }

    public String getVillage() {
        return village;
    }

    public String getMunicipality() {
        return municipality;
    }

    public String getState() {
        return state;
    }

    public String getCountry() {
        return country;
    }
}
