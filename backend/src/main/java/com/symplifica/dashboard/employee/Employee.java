package com.symplifica.dashboard.employee;

import com.symplifica.dashboard.validation.ValidationPatterns;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * {@code @NotBlank}/{@code @Email}/{@code @Size} are kept here too (not just
 * on the request DTO): Hibernate's built-in Bean Validation integration
 * re-validates entities on flush, giving a last line of defense against
 * invalid state reaching the database regardless of which code path created
 * the entity.
 */
@Entity
@Table(name = "employees")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 255)
    @Pattern(regexp = ValidationPatterns.PERSON_NAME)
    @Column(nullable = false)
    private String name;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false)
    private String city;

    @Size(max = 255)
    @Column
    private String position;

    @NotBlank
    @Email
    @Size(max = 255)
    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Employee() {
        // required by JPA
    }

    public Employee(String name, String city, String position, String email) {
        this.name = name;
        this.city = city;
        this.position = position;
        this.email = email;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCity() {
        return city;
    }

    public String getPosition() {
        return position;
    }

    public String getEmail() {
        return email;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void update(String name, String city, String position, String email) {
        this.name = name;
        this.city = city;
        this.position = position;
        this.email = email;
    }
}
