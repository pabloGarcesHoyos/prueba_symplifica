package com.symplifica.dashboard.auth;

import com.symplifica.dashboard.auth.dto.ChangePasswordRequest;
import com.symplifica.dashboard.auth.dto.CreateUserRequest;
import com.symplifica.dashboard.auth.dto.UserResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Everything here requires a valid JWT (see {@code SecurityConfig} — only
 * {@code /api/auth/login} is public). {@link Principal#getName()} resolves to
 * the JWT's {@code sub} claim: {@code JwtAuthenticationFilter} authenticates
 * with the username as the principal, so Spring MVC can inject it directly
 * as a method parameter without any extra lookup.
 */
@RestController
@RequestMapping(AuthController.AUTH_PATH)
public class UserController {

    private static final String USERS_PATH = AuthController.AUTH_PATH + "/usuarios";

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getProfile(Principal principal) {
        return ResponseEntity.ok(userService.getProfile(principal.getName()));
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(Principal principal, @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(principal.getName(), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/usuarios")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse created = userService.createUser(request);
        return ResponseEntity.created(URI.create(USERS_PATH + "/" + created.id())).body(created);
    }

    @GetMapping("/usuarios")
    public ResponseEntity<List<UserResponse>> listUsers() {
        return ResponseEntity.ok(userService.listUsers());
    }

    @DeleteMapping("/usuarios/{id}")
    public ResponseEntity<Void> deleteUser(Principal principal, @PathVariable Long id) {
        userService.deleteUser(principal.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
