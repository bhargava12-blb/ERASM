package com.erasm.mapper;

import com.erasm.dto.response.ProjectResponse;
import com.erasm.entity.Project;
import org.springframework.stereotype.Component;

@Component
public class ProjectMapper {

    public ProjectResponse toResponse(Project project) {
        if (project == null) {
            return null;
        }
        ProjectResponse response = new ProjectResponse();
        response.setId(project.getId());
        response.setName(project.getName());
        response.setClientName(project.getClientName());
        response.setStartDate(project.getStartDate());
        response.setEndDate(project.getEndDate());
        response.setTechnologyStack(project.getTechnologyStack());
        response.setBudget(project.getBudget());
        response.setStatus(project.getStatus().name());
        return response;
    }
}
