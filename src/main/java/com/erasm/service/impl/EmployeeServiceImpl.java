package com.erasm.service.impl;

import com.erasm.dto.request.CertificationRequest;
import com.erasm.dto.request.EmployeeRequest;
import com.erasm.dto.request.EmployeeSkillRequest;
import com.erasm.dto.response.CertificationResponse;
import com.erasm.dto.response.EmployeeResponse;
import com.erasm.dto.response.EmployeeSkillResponse;
import com.erasm.entity.Certification;
import com.erasm.entity.Employee;
import com.erasm.entity.EmployeeSkill;
import com.erasm.entity.Skill;
import com.erasm.entity.User;
import com.erasm.exception.DuplicateResourceException;
import com.erasm.exception.EmployeeNotFoundException;
import com.erasm.exception.ResourceInUseException;
import com.erasm.exception.SkillNotFoundException;
import com.erasm.exception.UserNotFoundException;
import com.erasm.mapper.EmployeeMapper;
import com.erasm.repository.AllocationRepository;
import com.erasm.repository.CertificationRepository;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.EmployeeSkillRepository;
import com.erasm.repository.SkillRepository;
import com.erasm.repository.UserRepository;
import com.erasm.service.AuditLogService;
import com.erasm.service.EmployeeService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeServiceImpl implements EmployeeService {

    private static final Logger logger = LoggerFactory.getLogger(EmployeeServiceImpl.class);

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final EmployeeSkillRepository employeeSkillRepository;
    private final CertificationRepository certificationRepository;
    private final AllocationRepository allocationRepository;
    private final EmployeeMapper employeeMapper;
    private final AuditLogService auditLogService;

    public EmployeeServiceImpl(EmployeeRepository employeeRepository,
                                UserRepository userRepository,
                                SkillRepository skillRepository,
                                EmployeeSkillRepository employeeSkillRepository,
                                CertificationRepository certificationRepository,
                                AllocationRepository allocationRepository,
                                EmployeeMapper employeeMapper,
                                AuditLogService auditLogService) {
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
        this.employeeSkillRepository = employeeSkillRepository;
        this.certificationRepository = certificationRepository;
        this.allocationRepository = allocationRepository;
        this.employeeMapper = employeeMapper;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAllEmployees() {
        return employeeRepository.findAll().stream().map(employeeMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        return employeeMapper.toResponse(findEmployeeOrThrow(id));
    }

    @Override
    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        Employee employee = new Employee();
        employee.setName(request.getName());
        employee.setDepartment(request.getDepartment());
        employee.setDesignation(request.getDesignation());

        if (request.getUserId() != null) {
            if (employeeRepository.existsByUserId(request.getUserId())) {
                throw new DuplicateResourceException("This user account is already linked to another employee profile");
            }
            User user = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new UserNotFoundException("No user found with id " + request.getUserId()));
            employee.setUser(user);
        }

        Employee saved = employeeRepository.save(employee);
        logger.info("New employee profile created");
        auditLogService.log("CREATE", "Employee", saved.getId(), "Employee profile created: " + saved.getName());
        return employeeMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {
        Employee employee = findEmployeeOrThrow(id);
        employee.setName(request.getName());
        employee.setDepartment(request.getDepartment());
        employee.setDesignation(request.getDesignation());
        Employee updated = employeeRepository.save(employee);
        logger.info("Employee profile updated");
        auditLogService.log("UPDATE", "Employee", id, "Employee profile updated");
        return employeeMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void deleteEmployee(Long id) {
        Employee employee = findEmployeeOrThrow(id);

        long allocationCount = allocationRepository.findByEmployeeId(id).size();
        if (allocationCount > 0) {
            throw new ResourceInUseException(
                    "Cannot delete employee '" + employee.getName() + "' because " + allocationCount
                            + " allocation record(s) reference them. Release the allocation(s) first "
                            + "(PUT /allocations/{id}/release), then delete the employee.");
        }

        employeeRepository.delete(employee);
        logger.info("Employee profile deleted");
        auditLogService.log("DELETE", "Employee", id, "Employee profile deleted: " + employee.getName());
    }

    @Override
    @Transactional
    public EmployeeSkillResponse addSkillToEmployee(Long employeeId, EmployeeSkillRequest request) {
        Employee employee = findEmployeeOrThrow(employeeId);
        Skill skill = skillRepository.findById(request.getSkillId())
                .orElseThrow(() -> new SkillNotFoundException("No skill found with id " + request.getSkillId()));

        employeeSkillRepository.findByEmployeeIdAndSkillId(employeeId, request.getSkillId())
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("This skill is already on the employee's profile. Use update instead.");
                });

        EmployeeSkill employeeSkill = new EmployeeSkill();
        employeeSkill.setEmployee(employee);
        employeeSkill.setSkill(skill);
        employeeSkill.setLevel(request.getLevel());
        employeeSkill.setExperienceYears(request.getExperienceYears());

        EmployeeSkill saved = employeeSkillRepository.save(employeeSkill);
        logger.info("Skill added to employee profile");
        auditLogService.log("ADD_SKILL", "Employee", employeeId, "Skill added: " + skill.getName());
        return employeeMapper.toSkillResponse(saved);
    }

    @Override
    @Transactional
    public EmployeeSkillResponse updateEmployeeSkill(Long employeeId, Long skillId, EmployeeSkillRequest request) {
        EmployeeSkill employeeSkill = employeeSkillRepository.findByEmployeeIdAndSkillId(employeeId, skillId)
                .orElseThrow(() -> new SkillNotFoundException("Employee does not have this skill on their profile"));

        employeeSkill.setLevel(request.getLevel());
        employeeSkill.setExperienceYears(request.getExperienceYears());
        EmployeeSkill updated = employeeSkillRepository.save(employeeSkill);
        logger.info("Employee skill level updated");
        auditLogService.log("UPDATE_SKILL", "Employee", employeeId, "Skill level updated for " + updated.getSkill().getName());
        return employeeMapper.toSkillResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeSkillResponse> getEmployeeSkills(Long employeeId) {
        findEmployeeOrThrow(employeeId);
        return employeeSkillRepository.findByEmployeeId(employeeId).stream()
                .map(employeeMapper::toSkillResponse)
                .toList();
    }

    @Override
    @Transactional
    public CertificationResponse addCertification(Long employeeId, CertificationRequest request) {
        Employee employee = findEmployeeOrThrow(employeeId);

        Certification certification = new Certification();
        certification.setEmployee(employee);
        certification.setName(request.getName());
        certification.setIssuingOrganization(request.getIssuingOrganization());
        certification.setIssuedDate(request.getIssuedDate());

        Certification saved = certificationRepository.save(certification);
        logger.info("Certification added to employee profile");
        auditLogService.log("ADD_CERTIFICATION", "Employee", employeeId, "Certification added: " + saved.getName());
        return employeeMapper.toCertificationResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CertificationResponse> getCertifications(Long employeeId) {
        findEmployeeOrThrow(employeeId);
        return certificationRepository.findByEmployeeId(employeeId).stream()
                .map(employeeMapper::toCertificationResponse)
                .toList();
    }

    private Employee findEmployeeOrThrow(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("No employee found with id " + id));
    }
}
