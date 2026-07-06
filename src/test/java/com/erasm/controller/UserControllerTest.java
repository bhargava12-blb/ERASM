package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.dto.request.AssignRoleRequest;
import com.erasm.dto.request.ChangePasswordRequest;
import com.erasm.dto.response.UserResponse;
import com.erasm.entity.RoleName;
import com.erasm.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Module 1 - User Management. Every endpoint here is Admin-only; this test
 * verifies that boundary is genuinely enforced through the real security chain.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllUsers_asAdmin_isAllowed() throws Exception {
        Mockito.when(userService.getAllUsers()).thenReturn(List.of(new UserResponse()));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void getAllUsers_asNonAdmin_isForbidden() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllUsers_withoutAuthentication_isUnauthorized() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteUser_asAdmin_isAllowed() throws Exception {
        mockMvc.perform(delete("/users/5")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());

        Mockito.verify(userService).deleteUser(5L);
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void deleteUser_asEmployee_isForbidden() throws Exception {
        mockMvc.perform(delete("/users/5")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void assignRole_asAdmin_isAllowed() throws Exception {
        AssignRoleRequest request = new AssignRoleRequest();
        request.setRole(RoleName.RESOURCE_MANAGER);

        UserResponse response = new UserResponse();
        response.setId(5L);
        response.setRole("RESOURCE_MANAGER");
        Mockito.when(userService.assignRole(Mockito.eq(5L), Mockito.any())).thenReturn(response);

        mockMvc.perform(put("/users/5/assign-role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "DELIVERY_MANAGER")
    void assignRole_asNonAdmin_isForbidden() throws Exception {
        AssignRoleRequest request = new AssignRoleRequest();
        request.setRole(RoleName.RESOURCE_MANAGER);

        mockMvc.perform(put("/users/5/assign-role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void changePassword_asAdmin_isAllowed() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("OldPass123");
        request.setNewPassword("NewPass456");

        mockMvc.perform(put("/users/5/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());

        Mockito.verify(userService).changePassword(Mockito.eq(5L), Mockito.any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void changePassword_blankNewPassword_isRejectedByValidation() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("OldPass123");
        request.setNewPassword("");

        mockMvc.perform(put("/users/5/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isBadRequest());
    }
}
