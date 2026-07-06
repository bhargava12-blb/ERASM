package com.erasm.dto.response;

import java.util.List;

public class ResourceRequestResponse {

    private Long id;
    private Long projectId;
    private String projectName;
    private String status;
    private String rejectionReason;
    private List<RequiredSkillResponse> requiredSkills;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public List<RequiredSkillResponse> getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(List<RequiredSkillResponse> requiredSkills) {
        this.requiredSkills = requiredSkills;
    }
}
