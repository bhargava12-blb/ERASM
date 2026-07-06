package com.erasm.security;

import com.erasm.repository.EmployeeRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Small helper used inside @PreAuthorize SpEL expressions so that Employees can
 * manage their own skill/certification records ("self-service") while Admins
 * retain full access to every employee's data.
 *
 * Example usage: @PreAuthorize("hasRole('ADMIN') or @employeeSecurity.isSelf(#employeeId, authentication)")
 */
@Component("employeeSecurity")
public class EmployeeSecurity {

    private final EmployeeRepository employeeRepository;

    public EmployeeSecurity(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public boolean isSelf(Long employeeId, Authentication authentication) {
        if (authentication == null || employeeId == null) {
            return false;
        }
        return employeeRepository.existsByIdAndUser_EmailIgnoreCase(employeeId, authentication.getName());
    }
}
