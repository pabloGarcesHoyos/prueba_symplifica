package com.symplifica.dashboard.geolocation;

/**
 * A single autocomplete suggestion. {@code city} is the short, normalized
 * name meant to be persisted as {@code Employee.city} and reused later to
 * resolve coordinates (e.g. "Bogotá") — {@code displayName} is the longer,
 * disambiguated label meant only for showing the user context (department,
 * country) in the dropdown.
 */
public record CitySuggestion(String city, String displayName, Double latitude, Double longitude) {
}
