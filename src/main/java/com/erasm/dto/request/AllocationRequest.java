package com.erasm.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public class AllocationRequest {

    @NotNull(message = "Employee id is required")
    private Long employeeId;

    @NotNull(message = "Project id is required")
    private Long projectId;

    @NotNull(message = "Allocation percentage is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Allocation percentage must be greater than 0")
    @DecimalMax(value = "100.0", message = "Allocation percentage cannot exceed 100")
    private Double allocationPercentage;

    private LocalDate startDate;

    private LocalDate endDate;

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public Double getAllocationPercentage() {
        return allocationPercentage;
    }

    public void setAllocationPercentage(Double allocationPercentage) {
        this.allocationPercentage = allocationPercentage;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
}
