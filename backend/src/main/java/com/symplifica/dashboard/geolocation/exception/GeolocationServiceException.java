package com.symplifica.dashboard.geolocation.exception;

/**
 * Unchecked domain exception raised for any failure resolving geolocation data:
 * invalid input, no results found, provider unreachable, or an unparsable response.
 * Low-level exceptions (HTTP client errors, XML parsing errors) are always wrapped
 * into this type before leaving the geolocation module.
 */
public class GeolocationServiceException extends RuntimeException {

    public GeolocationServiceException(String message) {
        super(message);
    }

    public GeolocationServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
