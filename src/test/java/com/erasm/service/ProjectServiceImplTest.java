package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.erasm.dto.request.ProjectRequest;
import com.erasm.dto.response.ProjectResponse;
import com.erasm.entity.Project;
import com.erasm.entity.ProjectStatus;
import com.erasm.exception.ProjectNotFoundException;
import com.erasm.mapper.ProjectMapper;
import com.erasm.repository.ProjectRepository;
import com.erasm.service.impl.ProjectServiceImpl;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMapper projectMapper;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private ProjectServiceImpl projectService;

    private Project project;

    @BeforeEach
    void setUp() {
        project = new Project();
        project.setId(1L);
        project.setName("Healthcare Portal");
        project.setStatus(ProjectStatus.ACTIVE);
    }

    @Test
    void createProject_setsStatusActiveByDefault() {
        ProjectRequest request = new ProjectRequest();
        request.setName("Banking Suite");
        request.setClientName("Acme Bank");
        request.setStartDate(LocalDate.now());

        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));
        when(projectMapper.toResponse(any(Project.class))).thenAnswer(inv -> {
            Project p = inv.getArgument(0);
            ProjectResponse response = new ProjectResponse();
            response.setName(p.getName());
            response.setStatus(p.getStatus().name());
            return response;
        });

        ProjectResponse response = projectService.createProject(request);

        assertThat(response.getStatus()).isEqualTo("ACTIVE");
        assertThat(response.getName()).isEqualTo("Banking Suite");
    }

    @Test
    void closeProject_setsStatusToClosed() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));
        when(projectMapper.toResponse(any(Project.class))).thenAnswer(inv -> {
            Project p = inv.getArgument(0);
            ProjectResponse response = new ProjectResponse();
            response.setStatus(p.getStatus().name());
            return response;
        });

        ProjectResponse response = projectService.closeProject(1L);

        assertThat(response.getStatus()).isEqualTo("CLOSED");
    }

    @Test
    void getProjectById_withUnknownId_throwsProjectNotFoundException() {
        when(projectRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.getProjectById(404L))
                .isInstanceOf(ProjectNotFoundException.class);
    }
}
