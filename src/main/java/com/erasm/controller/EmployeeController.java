package com.erasm.controller;

import com.erasm.dto.request.CertificationRequest;
import com.erasm.dto.request.EmployeeRequest;
import com.erasm.dto.request.EmployeeSkillRequest;
import com.erasm.dto.response.CertificationResponse;
import com.erasm.dto.response.EmployeeResponse;
import com.erasm.dto.response.EmployeeSkillResponse;
import com.erasm.dto.response.SimpleMessageResponse;
import com.erasm.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Module 3 & core Employee APIs. Basic CRUD is Admin-managed, while skill and
 * certification self-service is opened up to the Employee who owns the profile
 * as well.
 */
@RestController
@RequestMapping("/employees")
@Tag(name = "Employee Management", description = "Employee CRUD plus self-service skill and certification profile")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY_MANAGER','RESOURCE_MANAGER','AUDITOR')")
    @Operation(summary = "List all employees")
    public ResponseEntity<List<EmployeeResponse>> getAllEmployees() {
        return ResponseEntity.ok(employeeService.getAllEmployees());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY_MANAGER','RESOURCE_MANAGER','AUDITOR') or @employeeSecurity.isSelf(#id, authentication)")
    @Operation(summary = "Get a single employee's full profile")
    public ResponseEntity<EmployeeResponse> getEmployeeById(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getEmployeeById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create an employee profile")
    public ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.createEmployee(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @employeeSecurity.isSelf(#id, authentication)")
    @Operation(summary = "Update an employee profile")
    public ResponseEntity<EmployeeResponse> updateEmployee(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.ok(employeeService.updateEmployee(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete an employee profile")
    public ResponseEntity<SimpleMessageResponse> deleteEmployee(@PathVariable Long id) {
        employeeService.deleteEmployee(id);
        return ResponseEntity.ok(new SimpleMessageResponse("Employee deleted successfully"));
    }

    // ---------------------------------------------------------------
    // Module 3 - Employee Skill Profile
    // ---------------------------------------------------------------

    @GetMapping("/{id}/skills")
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY_MANAGER','RESOURCE_MANAGER','AUDITOR') or @employeeSecurity.isSelf(#id, authentication)")
    @Operation(summary = "List an employee's skills")
    public ResponseEntity<List<EmployeeSkillResponse>> getEmployeeSkills(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getEmployeeSkills(id));
    }

    @PostMapping("/{id}/skills")
    @PreAuthorize("hasRole('ADMIN') or @employeeSecurity.isSelf(#id, authentication)")
    @Operation(summary = "Add a skill to an employee's profile")
    public ResponseEntity<EmployeeSkillResponse> addSkill(@PathVariable Long id, @Valid @RequestBody EmployeeSkillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.addSkillToEmployee(id, request));
    }

    @PutMapping("/{id}/skills/{skillId}")
    @PreAuthorize("hasRole('ADMIN') or @employeeSecurity.isSelf(#id, authentication)")
    @Operation(summary = "Update the proficiency level / experience of an employee's skill")
    public ResponseEntity<EmployeeSkillResponse> updateSkill(@PathVariable Long id, @PathVariable Long skillId,
                                                              @Valid @RequestBody EmployeeSkillRequest request) {
        return ResponseEntity.ok(employeeService.updateEmployeeSkill(id, skillId, request));
    }

    // ---------------------------------------------------------------
    // Certifications
    // ---------------------------------------------------------------

    @GetMapping("/{id}/certifications")
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY_MANAGER','RESOURCE_MANAGER','AUDITOR') or @employeeSecurity.isSelf(#id, authentication)")
    @Operation(summary = "List an employee's certifications")
    public ResponseEntity<List<CertificationResponse>> getCertifications(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getCertifications(id));
    }

    @PostMapping("/{id}/certifications")
    @PreAuthorize("hasRole('ADMIN') or @employeeSecurity.isSelf(#id, authentication)")
    @Operation(summary = "Add a certification to an employee's profile")
    public ResponseEntity<CertificationResponse> addCertification(@PathVariable Long id, @Valid @RequestBody CertificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.addCertification(id, request));
    }
}
