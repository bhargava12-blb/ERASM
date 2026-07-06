package com.erasm.mapper;

import com.erasm.dto.response.CertificationResponse;
import com.erasm.dto.response.EmployeeResponse;
import com.erasm.dto.response.EmployeeSkillResponse;
import com.erasm.entity.Certification;
import com.erasm.entity.Employee;
import com.erasm.entity.EmployeeSkill;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EmployeeMapper {

    public EmployeeResponse toResponse(Employee employee) {
        if (employee == null) {
            return null;
        }
        EmployeeResponse response = new EmployeeResponse();
        response.setId(employee.getId());
        response.setName(employee.getName());
        response.setDepartment(employee.getDepartment());
        response.setDesignation(employee.getDesignation());
        if (employee.getUser() != null) {
            response.setUserId(employee.getUser().getId());
            response.setEmail(employee.getUser().getEmail());
        }
        if (employee.getEmployeeSkills() != null) {
            List<EmployeeSkillResponse> skills = employee.getEmployeeSkills().stream()
                    .map(this::toSkillResponse)
                    .toList();
            response.setSkills(skills);
        }
        if (employee.getCertifications() != null) {
            List<CertificationResponse> certifications = employee.getCertifications().stream()
                    .map(this::toCertificationResponse)
                    .toList();
            response.setCertifications(certifications);
        }
        return response;
    }

    public EmployeeSkillResponse toSkillResponse(EmployeeSkill employeeSkill) {
        if (employeeSkill == null) {
            return null;
        }
        EmployeeSkillResponse response = new EmployeeSkillResponse();
        response.setId(employeeSkill.getId());
        response.setSkillId(employeeSkill.getSkill().getId());
        response.setSkillName(employeeSkill.getSkill().getName());
        response.setLevel(employeeSkill.getLevel().name());
        response.setExperienceYears(employeeSkill.getExperienceYears());
        return response;
    }

    public CertificationResponse toCertificationResponse(Certification certification) {
        if (certification == null) {
            return null;
        }
        CertificationResponse response = new CertificationResponse();
        response.setId(certification.getId());
        response.setName(certification.getName());
        response.setIssuingOrganization(certification.getIssuingOrganization());
        response.setIssuedDate(certification.getIssuedDate());
        return response;
    }
}
