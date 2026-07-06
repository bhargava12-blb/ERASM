package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.dto.request.LoginRequest;
import com.erasm.dto.request.RefreshTokenRequest;
import com.erasm.dto.request.RegisterRequest;
import com.erasm.dto.response.AuthResponse;
import com.erasm.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Auth endpoints are public (register/login/refresh-token) except logout,
 * which just requires any authenticated caller. Validated here through the
 * real security chain, not just service-layer mocks.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void register_withValidPayload_isAllowedWithoutAuthentication() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setName("Kavya Nair");
        request.setEmail("kavya.nair@example.com");
        request.setPassword("SecurePass123");

        AuthResponse response = new AuthResponse("access-token", "refresh-token", "kavya.nair@example.com", "EMPLOYEE");
        Mockito.when(authService.register(Mockito.any())).thenReturn(response);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void register_withInvalidEmail_isRejectedByValidation() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setName("Kavya Nair");
        request.setEmail("not-an-email");
        request.setPassword("SecurePass123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_withShortPassword_isRejectedByValidation() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setName("Kavya Nair");
        request.setEmail("kavya.nair@example.com");
        request.setPassword("short");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_withValidCredentials_isAllowedWithoutAuthentication() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("admin@erasm.com");
        request.setPassword("Admin@12345");

        AuthResponse response = new AuthResponse("access-token", "refresh-token", "admin@erasm.com", "ADMIN");
        Mockito.when(authService.login(Mockito.any())).thenReturn(response);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("admin@erasm.com");
        request.setPassword("WrongPassword");

        Mockito.when(authService.login(Mockito.any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshToken_withValidToken_isAllowedWithoutAuthentication() throws Exception {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("a-valid-refresh-token");

        AuthResponse response = new AuthResponse("new-access-token", "new-refresh-token", "admin@erasm.com", "ADMIN");
        Mockito.when(authService.refreshToken(Mockito.any())).thenReturn(response);

        mockMvc.perform(post("/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void refreshToken_withBlankToken_isRejectedByValidation() throws Exception {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("");

        mockMvc.perform(post("/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshToken_withInvalidToken_returns401() throws Exception {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("not-a-real-jwt");

        Mockito.when(authService.refreshToken(Mockito.any()))
                .thenThrow(new BadCredentialsException("Invalid or expired refresh token"));

        mockMvc.perform(post("/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void logout_asAuthenticatedUser_isAllowed() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void logout_withoutAuthentication_isUnauthorized() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isUnauthorized());
    }
}
