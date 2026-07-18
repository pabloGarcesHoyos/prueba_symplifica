package com.symplifica.dashboard.auth;

import com.symplifica.dashboard.auth.dto.LoginRequest;
import com.symplifica.dashboard.auth.dto.LoginResponse;
import com.symplifica.dashboard.auth.exception.InvalidCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username()).orElse(null);

        // A single boolean check covering both "user doesn't exist" and
        // "password doesn't match" — see InvalidCredentialsException's
        // Javadoc for why these must stay indistinguishable to the caller.
        boolean credentialsValid = user != null && passwordEncoder.matches(request.password(), user.getPassword());
        if (!credentialsValid) {
            throw new InvalidCredentialsException();
        }

        JwtService.IssuedToken issued = jwtService.issueToken(user.getUsername(), user.getRole());
        return new LoginResponse(issued.token(), issued.expiresAt());
    }
}
