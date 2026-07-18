package com.symplifica.dashboard.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.symplifica.dashboard.auth.dto.LoginRequest;
import com.symplifica.dashboard.auth.dto.LoginResponse;
import com.symplifica.dashboard.auth.exception.InvalidCredentialsException;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void login_correctCredentials_returnsIssuedToken() {
        User user = new User("admin", "hashed-password", Role.ADMIN);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct-password", "hashed-password")).thenReturn(true);
        Instant expiresAt = Instant.parse("2026-07-18T02:00:00Z");
        when(jwtService.issueToken("admin", Role.ADMIN)).thenReturn(new JwtService.IssuedToken("signed.jwt.token", expiresAt));

        LoginResponse response = authService.login(new LoginRequest("admin", "correct-password"));

        assertThat(response.token()).isEqualTo("signed.jwt.token");
        assertThat(response.expiresAt()).isEqualTo(expiresAt);
    }

    @Test
    void login_unknownUsername_throwsInvalidCredentialsException() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("ghost", "whatever")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Credenciales inválidas");
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentialsExceptionWithSameMessageAsUnknownUsername() {
        User user = new User("admin", "hashed-password", Role.ADMIN);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "hashed-password")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Credenciales inválidas");
    }
}
