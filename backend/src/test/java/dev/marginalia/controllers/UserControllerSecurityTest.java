package dev.marginalia.controllers;

import dev.marginalia.config.SecurityConfig;
import dev.marginalia.domain.Role;
import dev.marginalia.dto.UserDto;
import dev.marginalia.repositories.UserRepository;
import dev.marginalia.security.AppUserDetails;
import dev.marginalia.security.JwtService;
import dev.marginalia.services.UserService;
import dev.marginalia.support.TestUsers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserController.class)
@Import(SecurityConfig.class)
class UserControllerSecurityTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserService userService;

    @MockitoBean
    JwtService jwtService;

    @MockitoBean
    UserRepository userRepository;

    @Test
    void meRequiresASignedInUser() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void meReturnsTheCurrentUser() throws Exception {
        AppUserDetails editor = TestUsers.principal(Role.EDITOR);
        when(userService.get(editor.getId()))
                .thenReturn(new UserDto(editor.getId(), "Eve", "eve@test.dev", Role.EDITOR));

        mockMvc.perform(get("/api/v1/users/me").with(user(editor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EDITOR"));
    }

    @Test
    void onlyAdminsMayListUsers() throws Exception {
        mockMvc.perform(get("/api/v1/users").with(user(TestUsers.principal(Role.EDITOR))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/users").with(user(TestUsers.principal(Role.AUTHOR))))
                .andExpect(status().isForbidden());

        when(userService.list()).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/users").with(user(TestUsers.principal(Role.ADMIN))))
                .andExpect(status().isOk());
    }

    @Test
    void onlyAdminsMayChangeRoles() throws Exception {
        UUID target = UUID.randomUUID();
        String body = "{\"role\":\"EDITOR\"}";

        mockMvc.perform(put("/api/v1/users/{id}/role", target)
                        .with(user(TestUsers.principal(Role.EDITOR)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        when(userService.changeRole(eq(target), eq(Role.EDITOR)))
                .thenReturn(new UserDto(target, "Sam", "sam@test.dev", Role.EDITOR));
        mockMvc.perform(put("/api/v1/users/{id}/role", target)
                        .with(user(TestUsers.principal(Role.ADMIN)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EDITOR"));
    }

    @Test
    void anUnknownRoleIsRejected() throws Exception {
        mockMvc.perform(put("/api/v1/users/{id}/role", UUID.randomUUID())
                        .with(user(TestUsers.principal(Role.ADMIN)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"SUPERUSER\"}"))
                .andExpect(status().isBadRequest());
    }
}
