package com.symplifica.dashboard.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.stream.Stream;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

/**
 * Full-stack security test: real {@code SecurityFilterChain}, real {@link
 * JwtService} bean, H2-backed test profile — no mocks. Confirms the actual
 * production security wiring, complementing the isolated unit tests
 * ({@code JwtAuthenticationFilterTest}, {@code JwtServiceImplTest}).
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Value("${symplifica.jwt.secret}")
    private String jwtSecret;

    static Stream<Arguments> protectedEndpoints() {
        return Stream.of(
                Arguments.of(get("/api/empleados")),
                Arguments.of(get("/api/empleados/1")),
                Arguments.of(post("/api/empleados").contentType(MediaType.APPLICATION_JSON).content("{}")),
                Arguments.of(put("/api/empleados/1").contentType(MediaType.APPLICATION_JSON).content("{}")),
                Arguments.of(delete("/api/empleados/1")),
                Arguments.of(get("/api/empleados/1/beneficios")),
                Arguments.of(post("/api/beneficios").contentType(MediaType.APPLICATION_JSON).content("{}")),
                Arguments.of(put("/api/beneficios/1").contentType(MediaType.APPLICATION_JSON).content("{}")),
                Arguments.of(delete("/api/beneficios/1")),
                Arguments.of(get("/api/geolocation/ciudades/sugerencias").param("query", "Bog")),
                Arguments.of(get("/api/auth/me")),
                Arguments.of(put("/api/auth/me/password").contentType(MediaType.APPLICATION_JSON).content("{}")),
                Arguments.of(post("/api/auth/usuarios").contentType(MediaType.APPLICATION_JSON).content("{}")),
                Arguments.of(get("/api/auth/usuarios")),
                Arguments.of(delete("/api/auth/usuarios/1")));
    }

    @ParameterizedTest
    @MethodSource("protectedEndpoints")
    void everyBusinessEndpoint_withoutToken_returns401(RequestBuilder request) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    /**
     * Regression test: {@code RestAuthenticationEntryPoint} writes the JSON
     * error body manually (outside Spring MVC's message converters), which
     * defaults the response to ISO-8859-1 unless the character encoding is
     * set explicitly — this caught "sesión" being mangled into "sesi?n"
     * before {@code response.setCharacterEncoding("UTF-8")} was added.
     */
    @Test
    void unauthenticatedResponse_bodyIsCorrectlyEncodedAsUtf8() throws Exception {
        mockMvc.perform(get("/api/empleados"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado. Inicia sesión para continuar."));
    }

    @Test
    void protectedEndpoint_withManipulatedToken_returns401() throws Exception {
        String validToken = jwtService.issueToken("admin", Role.ADMIN).token();
        String manipulated = validToken.substring(0, validToken.length() - 6) + "AAAAAA";

        mockMvc.perform(get("/api/empleados").header(HttpHeaders.AUTHORIZATION, "Bearer " + manipulated))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withExpiredToken_returns401() throws Exception {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String expiredToken = Jwts.builder()
                .subject("admin")
                .claim("role", "ADMIN")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key)
                .compact();

        mockMvc.perform(get("/api/empleados").header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withValidToken_returns200() throws Exception {
        String token = jwtService.issueToken("admin", Role.ADMIN).token();

        mockMvc.perform(get("/api/empleados").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    /**
     * Regression guard for the {@code SecurityConfig} fix: {@code /api/auth/**}
     * used to be entirely {@code permitAll()} before {@code /me}/{@code /usuarios}
     * existed — confirms only {@code /login} stayed public and these two now
     * correctly require (and accept) a valid token.
     */
    @Test
    void meAndUsuariosEndpoints_withValidToken_returnOk() throws Exception {
        String token = jwtService.issueToken("admin", Role.ADMIN).token();

        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"));

        mockMvc.perform(get("/api/auth/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    /**
     * Confirms {@code /api/auth/login} isn't accidentally locked behind
     * authentication by the general security rule — it returns the real
     * {@code AuthService} 401 (wrong credentials), identifiable by its
     * distinct message, not the security filter chain's generic 401.
     */
    @Test
    void loginEndpoint_reachableWithoutToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"definitely-wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales inválidas"));
    }
}
