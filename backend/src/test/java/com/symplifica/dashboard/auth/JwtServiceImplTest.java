package com.symplifica.dashboard.auth;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

/**
 * Exercises the real JJWT signing/parsing round-trip (no mocking of the JWT
 * library itself) — {@link JwtAuthenticationFilterTest} covers the filter's
 * own logic with a mocked {@link JwtService}; this class covers the other
 * side, the actual token issuing/validation implementation.
 */
class JwtServiceImplTest {

    private static final String SECRET = "unit-test-jwt-secret-at-least-32-characters-long";

    private final JwtServiceImpl jwtService = new JwtServiceImpl(new JwtProperties(SECRET, 3_600_000L));

    @Test
    void issueToken_thenValidateToken_roundTripsUsernameAndRole() {
        JwtService.IssuedToken issued = jwtService.issueToken("admin", Role.ADMIN);

        var principal = jwtService.validateToken(issued.token());

        assertThat(principal).isPresent();
        assertThat(principal.get().username()).isEqualTo("admin");
        assertThat(principal.get().role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void issueToken_expirationMatchesConfiguredDuration() {
        long expirationMs = 60_000L;
        JwtServiceImpl shortLivedService = new JwtServiceImpl(new JwtProperties(SECRET, expirationMs));

        JwtService.IssuedToken issued = shortLivedService.issueToken("admin", Role.ADMIN);

        long actualDurationMs = issued.expiresAt().toEpochMilli() - System.currentTimeMillis();
        assertThat(actualDurationMs).isBetween(expirationMs - 5000, expirationMs + 5000);
    }

    @Test
    void validateToken_expiredToken_returnsEmpty() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String expiredToken = Jwts.builder()
                .subject("admin")
                .claim("role", "ADMIN")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key)
                .compact();

        assertThat(jwtService.validateToken(expiredToken)).isEmpty();
    }

    @Test
    void validateToken_tamperedSignature_returnsEmpty() {
        JwtService.IssuedToken issued = jwtService.issueToken("admin", Role.ADMIN);
        String tampered = issued.token().substring(0, issued.token().length() - 4) + "abcd";

        assertThat(jwtService.validateToken(tampered)).isEmpty();
    }

    @Test
    void validateToken_signedWithDifferentSecret_returnsEmpty() {
        SecretKey otherKey = Keys.hmacShaKeyFor("a-completely-different-signing-secret-value-here".getBytes(StandardCharsets.UTF_8));
        String tokenFromAnotherIssuer = Jwts.builder()
                .subject("admin")
                .claim("role", "ADMIN")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(otherKey)
                .compact();

        assertThat(jwtService.validateToken(tokenFromAnotherIssuer)).isEmpty();
    }

    @Test
    void validateToken_malformedToken_returnsEmpty() {
        assertThat(jwtService.validateToken("this-is-not-a-jwt-at-all")).isEmpty();
    }

    @Test
    void validateToken_blankToken_returnsEmpty() {
        assertThat(jwtService.validateToken("")).isEmpty();
    }
}
