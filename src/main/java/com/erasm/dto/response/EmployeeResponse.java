package com.erasm.dto.response;

import java.util.List;

public class EmployeeResponse {

    private Long id;
    private String name;
    private String department;
    private String designation;
    private Long userId;
    private String email;
    private List<EmployeeSkillResponse> skills;
    private List<CertificationResponse> certifications;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public List<EmployeeSkillResponse> getSkills() {
        return skills;
    }

    public void setSkills(List<EmployeeSkillResponse> skills) {
        this.skills = skills;
    }

    public List<CertificationResponse> getCertifications() {
        return certifications;
    }

    public void setCertifications(List<CertificationResponse> certifications) {
        this.certifications = certifications;
    }
}
