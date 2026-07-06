package com.erasm.service.impl;

import com.erasm.dto.response.ProjectAllocationReportResponse;
import com.erasm.dto.response.SkillReportResponse;
import com.erasm.dto.response.UtilizationResponse;
import com.erasm.entity.Project;
import com.erasm.entity.Skill;
import com.erasm.exception.ProjectNotFoundException;
import com.erasm.mapper.AllocationMapper;
import com.erasm.repository.AllocationRepository;
import com.erasm.repository.EmployeeSkillRepository;
import com.erasm.repository.ProjectRepository;
import com.erasm.repository.SkillRepository;
import com.erasm.service.ReportService;
import com.erasm.service.UtilizationService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportServiceImpl implements ReportService {

    private final SkillRepository skillRepository;
    private final EmployeeSkillRepository employeeSkillRepository;
    private final ProjectRepository projectRepository;
    private final AllocationRepository allocationRepository;
    private final AllocationMapper allocationMapper;
    private final UtilizationService utilizationService;

    public ReportServiceImpl(SkillRepository skillRepository,
                              EmployeeSkillRepository employeeSkillRepository,
                              ProjectRepository projectRepository,
                              AllocationRepository allocationRepository,
                              AllocationMapper allocationMapper,
                              UtilizationService utilizationService) {
        this.skillRepository = skillRepository;
        this.employeeSkillRepository = employeeSkillRepository;
        this.projectRepository = projectRepository;
        this.allocationRepository = allocationRepository;
        this.allocationMapper = allocationMapper;
        this.utilizationService = utilizationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SkillReportResponse> getSkillReport() {
        return skillRepository.findAll().stream().map(this::buildSkillReportRow).toList();
    }

    private SkillReportResponse buildSkillReportRow(Skill skill) {
        List<String> employeeNames = employeeSkillRepository.findBySkillId(skill.getId()).stream()
                .map(employeeSkill -> employeeSkill.getEmployee().getName())
                .toList();

        SkillReportResponse response = new SkillReportResponse();
        response.setSkillId(skill.getId());
        response.setSkillName(skill.getName());
        response.setEmployeeNames(employeeNames);
        response.setTotalEmployees(employeeNames.size());
        return response;
    }

    @Override
    public List<UtilizationResponse> getUtilizationReport() {
        return utilizationService.getUtilizationForAllEmployees();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectAllocationReportResponse getProjectAllocationReport(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("No project found with id " + projectId));

        ProjectAllocationReportResponse response = new ProjectAllocationReportResponse();
        response.setProjectId(project.getId());
        response.setProjectName(project.getName());
        response.setAllocations(allocationRepository.findByProjectId(projectId).stream()
                .map(allocationMapper::toResponse)
                .toList());
        return response;
    }
}
