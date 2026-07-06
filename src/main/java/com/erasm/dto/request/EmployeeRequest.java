package com.erasm.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Used by an Admin to create/update an employee profile record (the
 * personnel record, distinct from the User login account).
 */
public class EmployeeRequest {

    @NotBlank(message = "Name is required")
    private String name;

    private String department;

    private String designation;

    /** Id of the User account this employee profile should be linked to. */
    private Long userId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
