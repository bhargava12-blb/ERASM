package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.dto.request.AllocationRequest;
import com.erasm.dto.response.AllocationResponse;
import com.erasm.service.AllocationService;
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
 * Module 7 - Resource Allocation. Allocate/reallocate/release is restricted
 * to ADMIN and RESOURCE_MANAGER; read access is broader (adds DELIVERY_MANAGER
 * and AUDITOR).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AllocationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AllocationService allocationService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void createAllocation_asResourceManager_isAllowed() throws Exception {
        AllocationRequest request = new AllocationRequest();
        request.setEmployeeId(9L);
        request.setProjectId(5L);
        request.setAllocationPercentage(60.0);

        AllocationResponse response = new AllocationResponse();
        response.setId(1L);
        Mockito.when(allocationService.createAllocation(Mockito.any())).thenReturn(response);

        mockMvc.perform(post("/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "DELIVERY_MANAGER")
    void createAllocation_asDeliveryManager_isForbidden() throws Exception {
        // Delivery Managers raise resource requests but do not perform the
        // actual allocation - that is a Resource Manager responsibility.
        AllocationRequest request = new AllocationRequest();
        request.setEmployeeId(9L);
        request.setProjectId(5L);
        request.setAllocationPercentage(60.0);

        mockMvc.perform(post("/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createAllocation_percentageOver100_isRejectedByValidation() throws Exception {
        AllocationRequest request = new AllocationRequest();
        request.setEmployeeId(9L);
        request.setProjectId(5L);
        request.setAllocationPercentage(150.0);

        mockMvc.perform(post("/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "AUDITOR")
    void getAllAllocations_asAuditor_isAllowed() throws Exception {
        Mockito.when(allocationService.getAllAllocations()).thenReturn(List.of(new AllocationResponse()));

        mockMvc.perform(get("/allocations"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void getAllAllocations_asPlainEmployee_isForbidden() throws Exception {
        mockMvc.perform(get("/allocations"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void releaseAllocation_asResourceManager_isAllowed() throws Exception {
        AllocationResponse response = new AllocationResponse();
        response.setId(7L);
        response.setStatus("RELEASED");
        Mockito.when(allocationService.releaseAllocation(7L)).thenReturn(response);

        mockMvc.perform(put("/allocations/7/release")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void getAllAllocations_withoutAuthentication_isUnauthorized() throws Exception {
        mockMvc.perform(get("/allocations"))
                .andExpect(status().isUnauthorized());
    }
}
