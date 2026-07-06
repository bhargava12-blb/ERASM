package com.erasm.controller;

import com.erasm.dto.response.ProjectAllocationReportResponse;
import com.erasm.dto.response.SkillReportResponse;
import com.erasm.dto.response.UtilizationResponse;
import com.erasm.service.ReportService;
import com.erasm.service.UtilizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Module 8 - Utilization Dashboard, Module 10 - Reports. */
@RestController
@Tag(name = "Reports & Utilization", description = "Skill, utilization and project allocation reporting")
public class ReportController {

    private final ReportService reportService;
    private final UtilizationService utilizationService;

    public ReportController(ReportService reportService, UtilizationService utilizationService) {
        this.reportService = reportService;
        this.utilizationService = utilizationService;
    }

    @GetMapping("/utilization/{employeeId}")
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER','DELIVERY_MANAGER','AUDITOR') or @employeeSecurity.isSelf(#employeeId, authentication)")
    @Operation(summary = "Get billable % and bench % for a single employee")
    public ResponseEntity<UtilizationResponse> getEmployeeUtilization(@PathVariable Long employeeId) {
        return ResponseEntity.ok(utilizationService.getUtilizationForEmployee(employeeId));
    }

    @GetMapping("/utilization")
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER','DELIVERY_MANAGER','AUDITOR')")
    @Operation(summary = "Get billable % and bench % for every employee")
    public ResponseEntity<List<UtilizationResponse>> getAllUtilization() {
        return ResponseEntity.ok(utilizationService.getUtilizationForAllEmployees());
    }

    @GetMapping("/reports/skills")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    @Operation(summary = "Skill Report: employees grouped by skill")
    public ResponseEntity<List<SkillReportResponse>> getSkillReport() {
        return ResponseEntity.ok(reportService.getSkillReport());
    }

    @GetMapping("/reports/utilization")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR','RESOURCE_MANAGER','DELIVERY_MANAGER')")
    @Operation(summary = "Utilization Report: billable/bench percentage for every employee")
    public ResponseEntity<List<UtilizationResponse>> getUtilizationReport() {
        return ResponseEntity.ok(reportService.getUtilizationReport());
    }

    @GetMapping("/reports/project-allocation/{projectId}")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR','DELIVERY_MANAGER')")
    @Operation(summary = "Project Allocation Report: employees assigned to a given project")
    public ResponseEntity<ProjectAllocationReportResponse> getProjectAllocationReport(@PathVariable Long projectId) {
        return ResponseEntity.ok(reportService.getProjectAllocationReport(projectId));
    }
}
