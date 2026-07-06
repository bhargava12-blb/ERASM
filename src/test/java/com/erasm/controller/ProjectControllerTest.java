package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.dto.request.ProjectRequest;
import com.erasm.dto.response.ProjectResponse;
import com.erasm.service.ProjectService;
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
 * Module 4 - Project Management. GET endpoints are open to any authenticated
 * user; write endpoints are restricted to ADMIN and DELIVERY_MANAGER only.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProjectService projectService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "AUDITOR")
    void getAllProjects_anyAuthenticatedRole_isAllowed() throws Exception {
        Mockito.when(projectService.getAllProjects()).thenReturn(List.of(new ProjectResponse()));

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk());
    }

    @Test
    void getAllProjects_withoutAuthentication_isUnauthorized() throws Exception {
        mockMvc.perform(get("/projects"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "DELIVERY_MANAGER")
    void createProject_asDeliveryManager_isAllowed() throws Exception {
        ProjectRequest request = new ProjectRequest();
        request.setName("Healthcare Portal");

        ProjectResponse response = new ProjectResponse();
        response.setId(1L);
        response.setName("Healthcare Portal");
        Mockito.when(projectService.createProject(Mockito.any())).thenReturn(response);

        mockMvc.perform(post("/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void createProject_asResourceManager_isForbidden() throws Exception {
        ProjectRequest request = new ProjectRequest();
        request.setName("Healthcare Portal");

        mockMvc.perform(post("/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProject_blankName_isRejectedByValidation() throws Exception {
        ProjectRequest request = new ProjectRequest();
        request.setName("");

        mockMvc.perform(post("/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void closeProject_asAdmin_isAllowed() throws Exception {
        ProjectResponse response = new ProjectResponse();
        response.setId(3L);
        response.setStatus("CLOSED");
        Mockito.when(projectService.closeProject(3L)).thenReturn(response);

        mockMvc.perform(put("/projects/3/close")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void deleteProject_asEmployee_isForbidden() throws Exception {
        mockMvc.perform(delete("/projects/3")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }
}
