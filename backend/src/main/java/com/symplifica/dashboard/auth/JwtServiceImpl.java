package com.symplifica.dashboard.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * HS256 (symmetric) was chosen over RS256 (asymmetric): this backend is both
 * the sole issuer and the sole verifier of its tokens — nothing else needs to
 * verify a token independently without also holding the secret, which is
 * exactly the case HS256 (a single shared secret) is designed for. RS256
 * earns its complexity (key pair management, public key distribution) when a
 * separate service needs to verify tokens it didn't issue; that's not this
 * system's shape.
 */
@Service
class JwtServiceImpl implements JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtServiceImpl.class);
    private static final String ROLE_CLAIM = "role";

    private final SecretKey signingKey;
    private final long expirationMs;

    JwtServiceImpl(JwtProperties properties) {
        this.signingKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.expirationMs = properties.expirationMs();
    }

    @Override
    public IssuedToken issueToken(String username, Role role) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(expirationMs);
        String token = Jwts.builder()
                .subject(username)
                .claim(ROLE_CLAIM, role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
        return new IssuedToken(token, expiresAt);
    }

    @Override
    public Optional<AuthenticatedPrincipal> validateToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Role role = Role.valueOf(claims.get(ROLE_CLAIM, String.class));
            return Optional.of(new AuthenticatedPrincipal(claims.getSubject(), role));
        } catch (JwtException | IllegalArgumentException ex) {
            // Covers expired/malformed/forged tokens (JwtException hierarchy) and
            // a missing/unrecognized role claim (IllegalArgumentException from
            // Role.valueOf) — every case results in "not authenticated", never a
            // propagated exception that could surface as a 500.
            log.warn("Rejected JWT: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
