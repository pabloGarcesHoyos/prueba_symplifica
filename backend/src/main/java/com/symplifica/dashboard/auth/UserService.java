package com.symplifica.dashboard.auth;

import com.symplifica.dashboard.auth.dto.ChangePasswordRequest;
import com.symplifica.dashboard.auth.dto.CreateUserRequest;
import com.symplifica.dashboard.auth.dto.UserResponse;
import java.util.List;

/**
 * User management + self-service profile actions — kept separate from
 * {@link AuthService} (which is only about issuing a token from
 * credentials): this is CRUD over the {@code users} resource plus
 * "change my own password", a different concern from authentication itself.
 */
public interface UserService {

    UserResponse getProfile(String username);

    void changePassword(String username, ChangePasswordRequest request);

    UserResponse createUser(CreateUserRequest request);

    List<UserResponse> listUsers();

    void deleteUser(String requestingUsername, Long targetUserId);
}
