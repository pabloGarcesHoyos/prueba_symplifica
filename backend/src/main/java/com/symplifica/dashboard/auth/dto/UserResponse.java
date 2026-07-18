package com.symplifica.dashboard.auth.dto;

import com.symplifica.dashboard.auth.Role;
import com.symplifica.dashboard.auth.User;
import java.time.Instant;

/** Never carries the password hash — this is the only user shape the HTTP layer ever sees. */
public record UserResponse(Long id, String username, Role role, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole(), user.getCreatedAt());
    }
}
