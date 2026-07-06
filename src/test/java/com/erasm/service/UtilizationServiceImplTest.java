package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.erasm.entity.Allocation;
import com.erasm.entity.AllocationStatus;
import com.erasm.entity.Employee;
import com.erasm.repository.AllocationRepository;
import com.erasm.repository.EmployeeRepository;
import com.erasm.service.impl.UtilizationServiceImpl;
import com.erasm.dto.response.UtilizationResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Verifies the Billable % / Bench % calculation described in Module 8:
 * Billable % = (Billable Hours / Total Hours) x 100, Bench % = 100 - Billable %.
 */
@ExtendWith(MockitoExtension.class)
class UtilizationServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private AllocationRepository allocationRepository;

    @InjectMocks
    private UtilizationServiceImpl utilizationService;

    @Test
    void employeeWithNoActiveAllocations_is100PercentOnBench() {
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setName("Neha Iyer");

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(allocationRepository.findByEmployeeIdAndStatus(1L, AllocationStatus.ACTIVE)).thenReturn(List.of());

        UtilizationResponse response = utilizationService.getUtilizationForEmployee(1L);

        assertThat(response.getBillablePercentage()).isEqualTo(0.0);
        assertThat(response.getBenchPercentage()).isEqualTo(100.0);
    }

    @Test
    void employeeWithPartialAllocation_splitsBillableAndBench() {
        Employee employee = new Employee();
        employee.setId(2L);
        employee.setName("Rohit Verma");

        Allocation allocation = new Allocation();
        allocation.setAllocationPercentage(65.0);
        allocation.setStatus(AllocationStatus.ACTIVE);

        when(employeeRepository.findById(2L)).thenReturn(Optional.of(employee));
        when(allocationRepository.findByEmployeeIdAndStatus(2L, AllocationStatus.ACTIVE))
                .thenReturn(List.of(allocation));

        UtilizationResponse response = utilizationService.getUtilizationForEmployee(2L);

        assertThat(response.getBillablePercentage()).isEqualTo(65.0);
        assertThat(response.getBenchPercentage()).isEqualTo(35.0);
    }
}
