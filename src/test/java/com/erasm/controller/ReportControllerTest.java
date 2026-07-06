package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.dto.response.ProjectAllocationReportResponse;
import com.erasm.dto.response.SkillReportResponse;
import com.erasm.dto.response.UtilizationResponse;
import com.erasm.service.ReportService;
import com.erasm.service.UtilizationService;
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

/** Module 8 - Utilization Dashboard, Module 10 - Reports. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReportService reportService;

    @MockBean
    private UtilizationService utilizationService;

    @Test
    @WithMockUser(roles = "DELIVERY_MANAGER")
    void getEmployeeUtilization_asDeliveryManager_isAllowed() throws Exception {
        Mockito.when(utilizationService.getUtilizationForEmployee(9L)).thenReturn(new UtilizationResponse());

        mockMvc.perform(get("/utilization/9"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "kavya.nair@example.com", roles = "EMPLOYEE")
    void getEmployeeUtilization_asEmployeeViewingSomeoneElse_isForbidden() throws Exception {
        // employeeSecurity.isSelf(...) resolves against the real (mocked-out)
        // EmployeeRepository, which returns empty here, so "self" never matches.
        mockMvc.perform(get("/utilization/42"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "AUDITOR")
    void getAllUtilization_asAuditor_isAllowed() throws Exception {
        Mockito.when(utilizationService.getUtilizationForAllEmployees()).thenReturn(List.of(new UtilizationResponse()));

        mockMvc.perform(get("/utilization"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void getAllUtilization_asPlainEmployee_isForbidden() throws Exception {
        mockMvc.perform(get("/utilization"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getSkillReport_asAdmin_isAllowed() throws Exception {
        Mockito.when(reportService.getSkillReport()).thenReturn(List.of(new SkillReportResponse()));

        mockMvc.perform(get("/reports/skills"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void getSkillReport_asResourceManager_isForbidden() throws Exception {
        // Skill Report is stricter than the other reports - only ADMIN/AUDITOR.
        mockMvc.perform(get("/reports/skills"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void getUtilizationReport_asResourceManager_isAllowed() throws Exception {
        Mockito.when(reportService.getUtilizationReport()).thenReturn(List.of(new UtilizationResponse()));

        mockMvc.perform(get("/reports/utilization"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "DELIVERY_MANAGER")
    void getProjectAllocationReport_asDeliveryManager_isAllowed() throws Exception {
        Mockito.when(reportService.getProjectAllocationReport(5L)).thenReturn(new ProjectAllocationReportResponse());

        mockMvc.perform(get("/reports/project-allocation/5"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "RESOURCE_MANAGER")
    void getProjectAllocationReport_asResourceManager_isForbidden() throws Exception {
        mockMvc.perform(get("/reports/project-allocation/5"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllUtilization_withoutAuthentication_isUnauthorized() throws Exception {
        mockMvc.perform(get("/utilization"))
                .andExpect(status().isUnauthorized());
    }
}
