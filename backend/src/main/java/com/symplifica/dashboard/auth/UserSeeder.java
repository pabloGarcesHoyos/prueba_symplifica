package com.symplifica.dashboard.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates one initial admin user on startup, only if the {@code users} table
 * is completely empty — safe to leave enabled across restarts, it never
 * overwrites or duplicates. The seed password comes from
 * {@code ADMIN_SEED_PASSWORD} with a dev-only fallback; see application.yml
 * and the README for why that fallback must never be reused anywhere real.
 */
@Component
class UserSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(UserSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String seedUsername;
    private final String seedPassword;

    UserSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${symplifica.auth.seed-username:admin}") String seedUsername,
            @Value("${symplifica.auth.seed-password:ChangeMe123!Dev}") String seedPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedUsername = seedUsername;
        this.seedPassword = seedPassword;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        userRepository.save(new User(seedUsername, passwordEncoder.encode(seedPassword), Role.ADMIN));
        // Never log the password itself, hashed or not — only that seeding happened.
        log.info("Seeded initial admin user '{}'. Change this password before any real deployment.", seedUsername);
    }
}
