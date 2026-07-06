package com.erasm.service.impl;

import com.erasm.dto.response.UtilizationResponse;
import com.erasm.entity.Allocation;
import com.erasm.entity.AllocationStatus;
import com.erasm.entity.Employee;
import com.erasm.exception.EmployeeNotFoundException;
import com.erasm.repository.AllocationRepository;
import com.erasm.repository.EmployeeRepository;
import com.erasm.service.UtilizationService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Calculates each employee's Billable % and Bench % as required by Module 8.
 *
 * Note: the specification's formulas are hours based
 * (Billable % = Billable Hours / Total Hours x 100). Because the data model
 * (as defined by the 10 required tables) does not include a timesheet/hours
 * table, an employee's ACTIVE allocation percentage is used as the billable
 * proxy - i.e. a person allocated 60% across active projects is treated as
 * 60% billable and 40% bench, which mirrors the same formula using allocation
 * share instead of logged hours.
 */
@Service
public class UtilizationServiceImpl implements UtilizationService {

    private static final double FULL_CAPACITY = 100.0;

    private final EmployeeRepository employeeRepository;
    private final AllocationRepository allocationRepository;

    public UtilizationServiceImpl(EmployeeRepository employeeRepository, AllocationRepository allocationRepository) {
        this.employeeRepository = employeeRepository;
        this.allocationRepository = allocationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UtilizationResponse getUtilizationForEmployee(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException("No employee found with id " + employeeId));
        return buildUtilization(employee);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UtilizationResponse> getUtilizationForAllEmployees() {
        return employeeRepository.findAll().stream().map(this::buildUtilization).toList();
    }

    private UtilizationResponse buildUtilization(Employee employee) {
        double billable = allocationRepository.findByEmployeeIdAndStatus(employee.getId(), AllocationStatus.ACTIVE).stream()
                .mapToDouble(Allocation::getAllocationPercentage)
                .sum();
        billable = Math.min(billable, FULL_CAPACITY);
        double bench = FULL_CAPACITY - billable;

        UtilizationResponse response = new UtilizationResponse();
        response.setEmployeeId(employee.getId());
        response.setEmployeeName(employee.getName());
        response.setBillablePercentage(billable);
        response.setBenchPercentage(bench);
        return response;
    }
}
