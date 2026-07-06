package com.erasm.dto.response;

import java.util.List;

/** Project Allocation Report: employees currently assigned to a given project. */
public class ProjectAllocationReportResponse {

    private Long projectId;
    private String projectName;
    private List<AllocationResponse> allocations;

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

    public List<AllocationResponse> getAllocations() {
        return allocations;
    }

    public void setAllocations(List<AllocationResponse> allocations) {
        this.allocations = allocations;
    }
}
