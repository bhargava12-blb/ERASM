package com.erasm.service.impl;

import com.erasm.dto.request.ProjectRequest;
import com.erasm.dto.response.ProjectResponse;
import com.erasm.entity.Project;
import com.erasm.entity.ProjectStatus;
import com.erasm.exception.ProjectNotFoundException;
import com.erasm.mapper.ProjectMapper;
import com.erasm.repository.ProjectRepository;
import com.erasm.service.AuditLogService;
import com.erasm.service.ProjectService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectServiceImpl implements ProjectService {

    private static final Logger logger = LoggerFactory.getLogger(ProjectServiceImpl.class);

    private final ProjectRepository projectRepository;
    private final ProjectMapper projectMapper;
    private final AuditLogService auditLogService;

    public ProjectServiceImpl(ProjectRepository projectRepository, ProjectMapper projectMapper, AuditLogService auditLogService) {
        this.projectRepository = projectRepository;
        this.projectMapper = projectMapper;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream().map(projectMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long id) {
        return projectMapper.toResponse(findProjectOrThrow(id));
    }

    @Override
    @Transactional
    public ProjectResponse createProject(ProjectRequest request) {
        Project project = new Project();
        applyRequest(project, request);
        project.setStatus(ProjectStatus.ACTIVE);

        Project saved = projectRepository.save(project);
        logger.info("New project created");
        auditLogService.log("CREATE", "Project", saved.getId(), "Project created: " + saved.getName());
        return projectMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long id, ProjectRequest request) {
        Project project = findProjectOrThrow(id);
        applyRequest(project, request);
        Project updated = projectRepository.save(project);
        logger.info("Project updated");
        auditLogService.log("UPDATE", "Project", id, "Project details updated");
        return projectMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void deleteProject(Long id) {
        Project project = findProjectOrThrow(id);
        projectRepository.delete(project);
        logger.info("Project deleted");
        auditLogService.log("DELETE", "Project", id, "Project deleted: " + project.getName());
    }

    @Override
    @Transactional
    public ProjectResponse closeProject(Long id) {
        Project project = findProjectOrThrow(id);
        project.setStatus(ProjectStatus.CLOSED);
        Project updated = projectRepository.save(project);
        logger.info("Project closed");
        auditLogService.log("CLOSE", "Project", id, "Project marked as closed: " + updated.getName());
        return projectMapper.toResponse(updated);
    }

    private void applyRequest(Project project, ProjectRequest request) {
        project.setName(request.getName());
        project.setClientName(request.getClientName());
        project.setStartDate(request.getStartDate());
        project.setEndDate(request.getEndDate());
        project.setTechnologyStack(request.getTechnologyStack());
        project.setBudget(request.getBudget());
    }

    private Project findProjectOrThrow(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException("No project found with id " + id));
    }
}
