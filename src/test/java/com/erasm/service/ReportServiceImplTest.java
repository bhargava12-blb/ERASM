package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.erasm.dto.response.AllocationResponse;
import com.erasm.dto.response.ProjectAllocationReportResponse;
import com.erasm.dto.response.SkillReportResponse;
import com.erasm.dto.response.UtilizationResponse;
import com.erasm.entity.Allocation;
import com.erasm.entity.Employee;
import com.erasm.entity.EmployeeSkill;
import com.erasm.entity.Project;
import com.erasm.entity.Skill;
import com.erasm.exception.ProjectNotFoundException;
import com.erasm.mapper.AllocationMapper;
import com.erasm.repository.AllocationRepository;
import com.erasm.repository.EmployeeSkillRepository;
import com.erasm.repository.ProjectRepository;
import com.erasm.repository.SkillRepository;
import com.erasm.service.impl.ReportServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Module 10 - Reports: Skill Report, Utilization Report, Project Allocation Report. */
@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private EmployeeSkillRepository employeeSkillRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private AllocationRepository allocationRepository;

    @Mock
    private AllocationMapper allocationMapper;

    @Mock
    private UtilizationService utilizationService;

    @InjectMocks
    private ReportServiceImpl reportService;

    private Skill javaSkill;
    private Employee kavya;
    private Employee ravi;

    @BeforeEach
    void setUp() {
        javaSkill = new Skill();
        javaSkill.setId(3L);
        javaSkill.setName("Java");

        kavya = new Employee();
        kavya.setId(9L);
        kavya.setName("Kavya Nair");

        ravi = new Employee();
        ravi.setId(10L);
        ravi.setName("Ravi Kumar");
    }

    @Test
    void getSkillReport_groupsEmployeesUnderEachSkill() {
        when(skillRepository.findAll()).thenReturn(List.of(javaSkill));

        EmployeeSkill kavyaHasJava = new EmployeeSkill();
        kavyaHasJava.setEmployee(kavya);
        EmployeeSkill raviHasJava = new EmployeeSkill();
        raviHasJava.setEmployee(ravi);
        when(employeeSkillRepository.findBySkillId(3L)).thenReturn(List.of(kavyaHasJava, raviHasJava));

        List<SkillReportResponse> report = reportService.getSkillReport();

        assertThat(report).hasSize(1);
        SkillReportResponse row = report.get(0);
        assertThat(row.getSkillId()).isEqualTo(3L);
        assertThat(row.getSkillName()).isEqualTo("Java");
        assertThat(row.getEmployeeNames()).containsExactly("Kavya Nair", "Ravi Kumar");
        assertThat(row.getTotalEmployees()).isEqualTo(2);
    }

    @Test
    void getSkillReport_skillWithNoEmployees_reportsZeroCount() {
        when(skillRepository.findAll()).thenReturn(List.of(javaSkill));
        when(employeeSkillRepository.findBySkillId(3L)).thenReturn(List.of());

        List<SkillReportResponse> report = reportService.getSkillReport();

        assertThat(report.get(0).getTotalEmployees()).isZero();
        assertThat(report.get(0).getEmployeeNames()).isEmpty();
    }

    @Test
    void getSkillReport_noSkillsInCatalog_returnsEmptyList() {
        when(skillRepository.findAll()).thenReturn(List.of());

        assertThat(reportService.getSkillReport()).isEmpty();
    }

    @Test
    void getUtilizationReport_delegatesToUtilizationService() {
        UtilizationResponse response = new UtilizationResponse();
        response.setEmployeeId(9L);
        response.setEmployeeName("Kavya Nair");
        response.setBillablePercentage(60.0);
        response.setBenchPercentage(40.0);
        when(utilizationService.getUtilizationForAllEmployees()).thenReturn(List.of(response));

        List<UtilizationResponse> report = reportService.getUtilizationReport();

        assertThat(report).hasSize(1);
        assertThat(report.get(0).getEmployeeName()).isEqualTo("Kavya Nair");
    }

    @Test
    void getProjectAllocationReport_returnsProjectWithItsAllocations() {
        Project project = new Project();
        project.setId(5L);
        project.setName("Healthcare Portal");
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        Allocation allocation = new Allocation();
        allocation.setId(33L);
        when(allocationRepository.findByProjectId(5L)).thenReturn(List.of(allocation));

        AllocationResponse allocationResponse = new AllocationResponse();
        allocationResponse.setId(33L);
        allocationResponse.setEmployeeName("Kavya Nair");
        when(allocationMapper.toResponse(allocation)).thenReturn(allocationResponse);

        ProjectAllocationReportResponse report = reportService.getProjectAllocationReport(5L);

        assertThat(report.getProjectId()).isEqualTo(5L);
        assertThat(report.getProjectName()).isEqualTo("Healthcare Portal");
        assertThat(report.getAllocations()).hasSize(1);
        assertThat(report.getAllocations().get(0).getEmployeeName()).isEqualTo("Kavya Nair");
    }

    @Test
    void getProjectAllocationReport_unknownProjectId_throwsProjectNotFoundException() {
        when(projectRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.getProjectAllocationReport(999L))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void getProjectAllocationReport_projectWithNoAllocations_returnsEmptyAllocationList() {
        Project project = new Project();
        project.setId(6L);
        project.setName("Retail Analytics Platform");
        when(projectRepository.findById(6L)).thenReturn(Optional.of(project));
        when(allocationRepository.findByProjectId(6L)).thenReturn(List.of());

        ProjectAllocationReportResponse report = reportService.getProjectAllocationReport(6L);

        assertThat(report.getAllocations()).isEmpty();
    }
}
