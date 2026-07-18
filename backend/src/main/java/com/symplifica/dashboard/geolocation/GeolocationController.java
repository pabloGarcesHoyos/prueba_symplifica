package com.symplifica.dashboard.geolocation;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected by the default {@code SecurityConfig} rule (authenticated,
 * nothing under {@code /api/auth/**} needed here) — same as every other
 * business endpoint.
 */
@RestController
@RequestMapping("/api/geolocation")
public class GeolocationController {

    private final GeolocationClient geolocationClient;

    public GeolocationController(GeolocationClient geolocationClient) {
        this.geolocationClient = geolocationClient;
    }

    @GetMapping("/ciudades/sugerencias")
    public ResponseEntity<List<CitySuggestion>> suggestCities(@RequestParam(defaultValue = "") String query) {
        return ResponseEntity.ok(geolocationClient.suggestCities(query));
    }
}
