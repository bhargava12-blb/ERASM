package com.erasm.service;

import com.erasm.dto.request.CertificationRequest;
import com.erasm.dto.request.EmployeeRequest;
import com.erasm.dto.request.EmployeeSkillRequest;
import com.erasm.dto.response.CertificationResponse;
import com.erasm.dto.response.EmployeeResponse;
import com.erasm.dto.response.EmployeeSkillResponse;
import java.util.List;

public interface EmployeeService {

    List<EmployeeResponse> getAllEmployees();

    EmployeeResponse getEmployeeById(Long id);

    EmployeeResponse createEmployee(EmployeeRequest request);

    EmployeeResponse updateEmployee(Long id, EmployeeRequest request);

    void deleteEmployee(Long id);

    EmployeeSkillResponse addSkillToEmployee(Long employeeId, EmployeeSkillRequest request);

    EmployeeSkillResponse updateEmployeeSkill(Long employeeId, Long skillId, EmployeeSkillRequest request);

    List<EmployeeSkillResponse> getEmployeeSkills(Long employeeId);

    CertificationResponse addCertification(Long employeeId, CertificationRequest request);

    List<CertificationResponse> getCertifications(Long employeeId);
}
