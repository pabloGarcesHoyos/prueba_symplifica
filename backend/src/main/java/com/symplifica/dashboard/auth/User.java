package com.symplifica.dashboard.auth;

import com.symplifica.dashboard.validation.ValidationPatterns;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import org.hibernate.annotations.ColumnDefault;

/**
 * {@code password} always holds a BCrypt hash — this class never sees or
 * stores a plaintext password (see {@code AuthServiceImpl}/{@code UserSeeder},
 * which both hash before this entity is constructed or persisted).
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Pattern(regexp = ValidationPatterns.USERNAME)
    @Column(nullable = false, unique = true)
    private String username;

    @NotBlank
    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    // A DB-level DEFAULT (not just `nullable = false`) is required here: this
    // column was added to an already-existing, already-populated `users`
    // table (the seeded admin row predates it) by `ddl-auto: update` — found
    // by actually restarting against the real Postgres DB, where Hibernate's
    // `ALTER TABLE ... ADD COLUMN created_at ... NOT NULL` (no default) was
    // rejected by Postgres because the existing row has no value for it.
    // `@ColumnDefault` adds `DEFAULT CURRENT_TIMESTAMP` (backfilling existing
    // rows so the ALTER succeeds) while still letting Hibernate pick its own
    // dialect-appropriate column type — unlike a raw `columnDefinition`
    // string (tried first, and it broke the H2 test profile: `timestamptz`
    // isn't valid H2 syntax). `CURRENT_TIMESTAMP` is standard SQL understood
    // by both Postgres and H2, so this works on both. `Employee`/`Benefit`
    // never hit this because their tables were created fresh, with the
    // column present from the start.
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected User() {
        // required by JPA
    }

    public User(String username, String hashedPassword, Role role) {
        this.username = username;
        this.password = hashedPassword;
        this.role = role;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void changePassword(String newHashedPassword) {
        this.password = newHashedPassword;
    }
}
