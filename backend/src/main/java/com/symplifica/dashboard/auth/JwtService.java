package com.symplifica.dashboard.auth;

import java.time.Instant;
import java.util.Optional;

/**
 * Interface (not a concrete class dependency) for the same reason as
 * {@code GeolocationClient}: {@link JwtAuthenticationFilter} and
 * {@link AuthServiceImpl} depend on this contract, never on the JJWT-specific
 * implementation, so the signing/parsing library can be swapped or mocked in
 * tests without touching either of them.
 */
public interface JwtService {

    IssuedToken issueToken(String username, Role role);

    /**
     * Never throws — a missing, malformed, expired, or forged token simply
     * yields an empty result, and it's the caller's job to decide what an
     * absence of authentication means for the current request.
     */
    Optional<AuthenticatedPrincipal> validateToken(String token);

    record IssuedToken(String token, Instant expiresAt) {
    }

    record AuthenticatedPrincipal(String username, Role role) {
    }
}
