package com.symplifica.dashboard.geolocation;

/**
 * Provider-agnostic geolocation result. This is the only geolocation type the
 * rest of the system (e.g. the benefit module) should ever depend on — it carries
 * no Nominatim-specific annotations or fields.
 */
public record GeolocationCoordinates(Double latitude, Double longitude, String displayName) {
}
