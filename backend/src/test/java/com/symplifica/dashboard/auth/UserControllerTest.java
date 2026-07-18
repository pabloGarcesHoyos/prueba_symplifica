package com.symplifica.dashboard.auth;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.symplifica.dashboard.auth.dto.ChangePasswordRequest;
import com.symplifica.dashboard.auth.dto.CreateUserRequest;
import com.symplifica.dashboard.auth.dto.UserResponse;
import com.symplifica.dashboard.auth.exception.InvalidPasswordChangeException;
import com.symplifica.dashboard.auth.exception.UserDeletionNotAllowedException;
import com.symplifica.dashboard.auth.exception.UsernameAlreadyExistsException;
import com.symplifica.dashboard.exception.GlobalExceptionHandler;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Security filters disabled (see {@code EmployeeControllerTest} for why) — a
 * plain {@code Principal} is supplied directly to each request via
 * {@code .principal(...)}, standing in for what {@code JwtAuthenticationFilter}
 * would normally populate.
 */
@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @Test
    void getProfile_returnsOkWithOwnData() throws Exception {
        UserResponse response = new UserResponse(1L, "admin", Role.ADMIN, Instant.now());
        when(userService.getProfile("admin")).thenReturn(response);

        mockMvc.perform(get("/api/auth/me").principal(() -> "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void changePassword_validRequest_returnsNoContent() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest("current123", "NewPass123", "NewPass123");

        mockMvc.perform(put("/api/auth/me/password")
                        .principal(() -> "admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());
    }

    @Test
    void changePassword_incorrectCurrentPassword_returnsBadRequest() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest("wrong", "NewPass123", "NewPass123");
        doThrow(InvalidPasswordChangeException.incorrectCurrentPassword())
                .when(userService)
                .changePassword(eq("admin"), any(ChangePasswordRequest.class));

        mockMvc.perform(put("/api/auth/me/password")
                        .principal(() -> "admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La contraseña actual no es correcta."));
    }

    @Test
    void changePassword_weakNewPassword_returnsBadRequestWithFieldError() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest("current123", "weak", "weak");

        mockMvc.perform(put("/api/auth/me/password")
                        .principal(() -> "admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newPassword").exists());
    }

    @Test
    void createUser_validRequest_returnsCreatedWithLocationHeader() throws Exception {
        CreateUserRequest request = new CreateUserRequest("nuevo.usuario", "Password123", Role.ADMIN);
        UserResponse response = new UserResponse(2L, "nuevo.usuario", Role.ADMIN, Instant.now());
        when(userService.createUser(any(CreateUserRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/auth/usuarios/2"));
    }

    @Test
    void createUser_duplicateUsername_returnsConflict() throws Exception {
        CreateUserRequest request = new CreateUserRequest("admin", "Password123", Role.ADMIN);
        when(userService.createUser(any(CreateUserRequest.class)))
                .thenThrow(new UsernameAlreadyExistsException("admin"));

        mockMvc.perform(post("/api/auth/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("El usuario 'admin' ya existe."));
    }

    @Test
    void createUser_weakPassword_returnsBadRequest() throws Exception {
        CreateUserRequest request = new CreateUserRequest("nuevo", "weak", Role.ADMIN);

        mockMvc.perform(post("/api/auth/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void listUsers_returnsOkWithAllUsers() throws Exception {
        when(userService.listUsers()).thenReturn(
                List.of(new UserResponse(1L, "admin", Role.ADMIN, Instant.now())));

        mockMvc.perform(get("/api/auth/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void deleteUser_valid_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/auth/usuarios/2").principal(() -> "admin"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteUser_selfDeletion_returnsConflict() throws Exception {
        doThrow(UserDeletionNotAllowedException.selfDeletion()).when(userService).deleteUser("admin", 1L);

        mockMvc.perform(delete("/api/auth/usuarios/1").principal(() -> "admin"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No puedes eliminar tu propio usuario."));
    }

    @Test
    void deleteUser_lastRemainingUser_returnsConflict() throws Exception {
        doThrow(UserDeletionNotAllowedException.lastRemainingUser()).when(userService).deleteUser("admin", 2L);

        mockMvc.perform(delete("/api/auth/usuarios/2").principal(() -> "admin"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No se puede eliminar el último usuario del sistema."));
    }
}
