package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.dto.request.RejectRequest;
import com.erasm.dto.request.RequiredSkillRequest;
import com.erasm.dto.request.ResourceRequestRequest;
import com.erasm.dto.response.ResourceRequestResponse;
import com.erasm.service.ResourceRequestService;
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
 * Module 5 & 6 - Resource Request Management + Approval Workflow.
 * Create/submit is a DELIVERY_MANAGER action; review/approve/reject is a
 * RESOURCE_MANAGER action. ADMIN can do both.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResourceRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ResourceRequestService resourceRequestService;

    @Autowired
    private ObjectMapper objectMapper;

    private ResourceRequestRequest validCreateRequest() {
        ResourceRequestRequest request = new ResourceRequestRequest();
        request.setProjectId(5L);
        RequiredSkillRequest skillLine = new RequiredSkillRequest();
        skillLine.setSkillId(3L);
        skillLine.setRequiredCount(2);
        request.setRequiredSkills(List.of(skillLine));
        return request;
    }

    @Test
    @WithMockUser(roles = "DELIVERY_MANAGER")
    void createRequest_asDeliveryManager_isAllowed() throws Exception {
        ResourceRequestResponse response = new ResourceRequestResponse();
        response.setId(8L);
        response.setStatus("DRAFT");
        Mockito.when(resourceRequestService.createRequest(Mockito.any())).thenReturn(response);

        mockMvc.perform(post("/resource-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest()))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void createRequest_asResourceManager_isForbidden() throws Exception {
        // A Resource Manager approves/rejects requests but does not raise them.
        mockMvc.perform(post("/resource-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest()))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "DELIVERY_MANAGER")
    void createRequest_withNoRequiredSkills_isRejectedByValidation() throws Exception {
        ResourceRequestRequest request = new ResourceRequestRequest();
        request.setProjectId(5L);
        request.setRequiredSkills(List.of());

        mockMvc.perform(post("/resource-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void approveRequest_asResourceManager_isAllowed() throws Exception {
        ResourceRequestResponse response = new ResourceRequestResponse();
        response.setId(8L);
        response.setStatus("APPROVED");
        Mockito.when(resourceRequestService.approveRequest(8L)).thenReturn(response);

        mockMvc.perform(put("/resource-requests/8/approve")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "DELIVERY_MANAGER")
    void approveRequest_asDeliveryManager_isForbidden() throws Exception {
        mockMvc.perform(put("/resource-requests/8/approve")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void rejectRequest_withReason_isAllowed() throws Exception {
        RejectRequest request = new RejectRequest();
        request.setReason("Insufficient budget approval for this quarter");

        ResourceRequestResponse response = new ResourceRequestResponse();
        response.setId(8L);
        response.setStatus("REJECTED");
        response.setRejectionReason(request.getReason());
        Mockito.when(resourceRequestService.rejectRequest(Mockito.eq(8L), Mockito.any())).thenReturn(response);

        mockMvc.perform(put("/resource-requests/8/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void rejectRequest_withBlankReason_isRejectedByValidation() throws Exception {
        RejectRequest request = new RejectRequest();
        request.setReason("");

        mockMvc.perform(put("/resource-requests/8/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "AUDITOR")
    void getAllRequests_asAuditor_isAllowed() throws Exception {
        Mockito.when(resourceRequestService.getAllRequests()).thenReturn(List.of(new ResourceRequestResponse()));

        mockMvc.perform(get("/resource-requests"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void getAllRequests_asPlainEmployee_isForbidden() throws Exception {
        mockMvc.perform(get("/resource-requests"))
                .andExpect(status().isForbidden());
    }
}
