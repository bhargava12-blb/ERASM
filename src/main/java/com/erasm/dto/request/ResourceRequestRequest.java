package com.erasm.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class ResourceRequestRequest {

    @NotNull(message = "Project id is required")
    private Long projectId;

    @NotEmpty(message = "At least one required skill must be specified")
    @Valid
    private List<RequiredSkillRequest> requiredSkills;

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public List<RequiredSkillRequest> getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(List<RequiredSkillRequest> requiredSkills) {
        this.requiredSkills = requiredSkills;
    }
}
