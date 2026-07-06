package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.dto.response.AuditLogResponse;
import com.erasm.service.AuditLogService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Module 9 - Audit Management. Restricted to ADMIN and AUDITOR only. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuditLogService auditLogService;

    @Test
    @WithMockUser(roles = "AUDITOR")
    void getAllLogs_asAuditor_isAllowed() throws Exception {
        Mockito.when(auditLogService.getAllLogs()).thenReturn(List.of(new AuditLogResponse()));

        mockMvc.perform(get("/audit-logs"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllLogs_asAdmin_isAllowed() throws Exception {
        Mockito.when(auditLogService.getAllLogs()).thenReturn(List.of());

        mockMvc.perform(get("/audit-logs"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "DELIVERY_MANAGER")
    void getAllLogs_asDeliveryManager_isForbidden() throws Exception {
        mockMvc.perform(get("/audit-logs"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void getAllLogs_asResourceManager_isForbidden() throws Exception {
        mockMvc.perform(get("/audit-logs"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void getAllLogs_asEmployee_isForbidden() throws Exception {
        mockMvc.perform(get("/audit-logs"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllLogs_withoutAuthentication_isUnauthorized() throws Exception {
        mockMvc.perform(get("/audit-logs"))
                .andExpect(status().isUnauthorized());
    }
}
