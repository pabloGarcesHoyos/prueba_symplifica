package com.symplifica.dashboard.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.symplifica.dashboard.auth.dto.ChangePasswordRequest;
import com.symplifica.dashboard.auth.dto.CreateUserRequest;
import com.symplifica.dashboard.auth.dto.UserResponse;
import com.symplifica.dashboard.auth.exception.InvalidPasswordChangeException;
import com.symplifica.dashboard.auth.exception.UserDeletionNotAllowedException;
import com.symplifica.dashboard.auth.exception.UserNotFoundException;
import com.symplifica.dashboard.auth.exception.UsernameAlreadyExistsException;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * {@link UserRepository} and {@link PasswordEncoder} are mocked with
 * Mockito — no real database, no real BCrypt hashing.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(userRepository, passwordEncoder);
    }

    @Test
    void getProfile_existingUser_returnsMappedResponse() {
        User user = withId(new User("admin", "hashed", Role.ADMIN), 1L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        UserResponse response = userService.getProfile("admin");

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.username()).isEqualTo("admin");
        assertThat(response.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void getProfile_unknownUser_throwsUserNotFoundException() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getProfile("ghost")).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void changePassword_correctCurrentPasswordAndMatchingNew_updatesHash() {
        User user = withId(new User("admin", "old-hash", Role.ADMIN), 1L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("current123", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("NewPass123", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("NewPass123")).thenReturn("new-hash");

        userService.changePassword("admin", new ChangePasswordRequest("current123", "NewPass123", "NewPass123"));

        assertThat(user.getPassword()).isEqualTo("new-hash");
        verify(userRepository).save(user);
    }

    @Test
    void changePassword_incorrectCurrentPassword_throwsAndDoesNotSave() {
        User user = withId(new User("admin", "old-hash", Role.ADMIN), 1L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);

        assertThatThrownBy(() ->
                        userService.changePassword("admin", new ChangePasswordRequest("wrong", "NewPass123", "NewPass123")))
                .isInstanceOf(InvalidPasswordChangeException.class)
                .hasMessage("La contraseña actual no es correcta.");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void changePassword_newAndConfirmationDoNotMatch_throwsAndDoesNotSave() {
        User user = withId(new User("admin", "old-hash", Role.ADMIN), 1L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("current123", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> userService.changePassword(
                        "admin", new ChangePasswordRequest("current123", "NewPass123", "Different123")))
                .isInstanceOf(InvalidPasswordChangeException.class)
                .hasMessage("La nueva contraseña y su confirmación no coinciden.");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void changePassword_newPasswordSameAsCurrent_throwsAndDoesNotSave() {
        User user = withId(new User("admin", "old-hash", Role.ADMIN), 1L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("current123", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> userService.changePassword(
                        "admin", new ChangePasswordRequest("current123", "current123", "current123")))
                .isInstanceOf(InvalidPasswordChangeException.class)
                .hasMessage("La nueva contraseña no puede ser igual a la actual.");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void createUser_newUsername_persistsHashedPasswordAndReturnsResponse() {
        when(userRepository.findByUsername("nuevo")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Password123")).thenReturn("hashed-password");
        User saved = withId(new User("nuevo", "hashed-password", Role.ADMIN), 2L);
        when(userRepository.save(any(User.class))).thenReturn(saved);

        UserResponse response = userService.createUser(new CreateUserRequest("nuevo", "Password123", Role.ADMIN));

        assertThat(response.id()).isEqualTo(2L);
        assertThat(response.username()).isEqualTo("nuevo");
        verify(passwordEncoder).encode("Password123");
    }

    @Test
    void createUser_duplicateUsername_throwsUsernameAlreadyExistsException() {
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(new User("admin", "hash", Role.ADMIN)));

        assertThatThrownBy(() -> userService.createUser(new CreateUserRequest("admin", "Password123", Role.ADMIN)))
                .isInstanceOf(UsernameAlreadyExistsException.class);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void listUsers_returnsMappedResponses() {
        User first = withId(new User("admin", "hash", Role.ADMIN), 1L);
        User second = withId(new User("segundo", "hash", Role.ADMIN), 2L);
        when(userRepository.findAll()).thenReturn(List.of(first, second));

        List<UserResponse> users = userService.listUsers();

        assertThat(users).hasSize(2);
        assertThat(users).extracting(UserResponse::username).containsExactly("admin", "segundo");
    }

    @Test
    void deleteUser_differentUserAndMoreThanOneRemaining_deletesTarget() {
        User requester = withId(new User("admin", "hash", Role.ADMIN), 1L);
        User target = withId(new User("segundo", "hash", Role.ADMIN), 2L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(requester));
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(userRepository.count()).thenReturn(2L);

        userService.deleteUser("admin", 2L);

        verify(userRepository).delete(target);
    }

    @Test
    void deleteUser_selfDeletion_throwsAndDoesNotDelete() {
        User requester = withId(new User("admin", "hash", Role.ADMIN), 1L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(requester));
        when(userRepository.findById(1L)).thenReturn(Optional.of(requester));

        assertThatThrownBy(() -> userService.deleteUser("admin", 1L))
                .isInstanceOf(UserDeletionNotAllowedException.class)
                .hasMessage("No puedes eliminar tu propio usuario.");
        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    void deleteUser_lastRemainingUser_throwsAndDoesNotDelete() {
        User requester = withId(new User("admin", "hash", Role.ADMIN), 1L);
        User target = withId(new User("segundo", "hash", Role.ADMIN), 2L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(requester));
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(userRepository.count()).thenReturn(1L);

        assertThatThrownBy(() -> userService.deleteUser("admin", 2L))
                .isInstanceOf(UserDeletionNotAllowedException.class)
                .hasMessage("No se puede eliminar el último usuario del sistema.");
        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    void deleteUser_unknownTarget_throwsUserNotFoundException() {
        User requester = withId(new User("admin", "hash", Role.ADMIN), 1L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(requester));
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.deleteUser("admin", 999L)).isInstanceOf(UserNotFoundException.class);
    }

    private User withId(User user, Long id) {
        setField(user, "id", id);
        setField(user, "createdAt", Instant.now());
        return user;
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            Field field = User.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
