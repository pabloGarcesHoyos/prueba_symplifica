package com.symplifica.dashboard.auth;

import com.symplifica.dashboard.auth.dto.ChangePasswordRequest;
import com.symplifica.dashboard.auth.dto.CreateUserRequest;
import com.symplifica.dashboard.auth.dto.UserResponse;
import com.symplifica.dashboard.auth.exception.InvalidPasswordChangeException;
import com.symplifica.dashboard.auth.exception.UserDeletionNotAllowedException;
import com.symplifica.dashboard.auth.exception.UserNotFoundException;
import com.symplifica.dashboard.auth.exception.UsernameAlreadyExistsException;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Same {@code @Transactional(readOnly = true)}-by-default pattern as
 * {@code EmployeeServiceImpl}/{@code BenefitServiceImpl} — see those for the
 * full reasoning.
 */
@Service
@Transactional(readOnly = true)
class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserResponse getProfile(String username) {
        return UserResponse.from(getUserOrThrow(username));
    }

    @Override
    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        User user = getUserOrThrow(username);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw InvalidPasswordChangeException.incorrectCurrentPassword();
        }
        if (!request.newPassword().equals(request.confirmNewPassword())) {
            throw InvalidPasswordChangeException.confirmationMismatch();
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw InvalidPasswordChangeException.sameAsCurrentPassword();
        }

        // Known, documented limitation: any JWT already issued to this user
        // stays valid until it naturally expires — this is a stateless JWT
        // setup with no revocation list, and building one is disproportionate
        // complexity for this exercise's scope. See the README.
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.findByUsername(request.username()).isPresent()) {
            throw new UsernameAlreadyExistsException(request.username());
        }
        User user = new User(request.username(), passwordEncoder.encode(request.password()), request.role());
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> listUsers() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUser(String requestingUsername, Long targetUserId) {
        User requestingUser = getUserOrThrow(requestingUsername);
        User targetUser = userRepository.findById(targetUserId).orElseThrow(() -> new UserNotFoundException(targetUserId));

        if (requestingUser.getId().equals(targetUser.getId())) {
            throw UserDeletionNotAllowedException.selfDeletion();
        }
        if (userRepository.count() <= 1) {
            throw UserDeletionNotAllowedException.lastRemainingUser();
        }

        userRepository.delete(targetUser);
    }

    private User getUserOrThrow(String username) {
        return userRepository.findByUsername(username).orElseThrow(() -> new UserNotFoundException(username));
    }
}
