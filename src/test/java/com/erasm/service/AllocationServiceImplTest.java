package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.erasm.dto.request.AllocationRequest;
import com.erasm.entity.Allocation;
import com.erasm.entity.AllocationStatus;
import com.erasm.entity.Employee;
import com.erasm.entity.Project;
import com.erasm.exception.AllocationException;
import com.erasm.mapper.AllocationMapper;
import com.erasm.repository.AllocationRepository;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.ProjectRepository;
import com.erasm.service.impl.AllocationServiceImpl;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for the core allocation business rule: an employee's total ACTIVE
 * allocation across projects must never exceed 100%.
 */
@ExtendWith(MockitoExtension.class)
class AllocationServiceImplTest {

    @Mock
    private AllocationRepository allocationRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private AllocationMapper allocationMapper;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AllocationServiceImpl allocationService;

    private Employee employee;
    private Project projectA;
    private Project projectB;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        employee.setId(1L);
        employee.setName("Priya Sharma");

        projectA = new Project();
        projectA.setId(10L);
        projectA.setName("Healthcare Portal");

        projectB = new Project();
        projectB.setId(20L);
        projectB.setName("Banking Suite");
    }

    @Test
    void allocation_within100Percent_isAllowed() {
        // Employee already has a 60% active allocation; adding 40% brings the total to exactly 100%.
        Allocation existing = buildAllocation(1L, employee, projectA, 60.0, AllocationStatus.ACTIVE);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(projectRepository.findById(20L)).thenReturn(Optional.of(projectB));
        when(allocationRepository.findByEmployeeIdAndStatus(1L, AllocationStatus.ACTIVE))
                .thenReturn(List.of(existing));
        when(allocationRepository.save(any(Allocation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AllocationRequest request = new AllocationRequest();
        request.setEmployeeId(1L);
        request.setProjectId(20L);
        request.setAllocationPercentage(40.0);
        request.setStartDate(LocalDate.now());

        allocationService.createAllocation(request);
        // No exception should be thrown - 60 + 40 = 100 is allowed per the spec's own example.
    }

    @Test
    void allocation_exceeding100Percent_isRejected() {
        // Employee already has a 70% active allocation; adding 50% would push the total to 120%.
        Allocation existing = buildAllocation(1L, employee, projectA, 70.0, AllocationStatus.ACTIVE);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(projectRepository.findById(20L)).thenReturn(Optional.of(projectB));
        when(allocationRepository.findByEmployeeIdAndStatus(1L, AllocationStatus.ACTIVE))
                .thenReturn(List.of(existing));

        AllocationRequest request = new AllocationRequest();
        request.setEmployeeId(1L);
        request.setProjectId(20L);
        request.setAllocationPercentage(50.0);
        request.setStartDate(LocalDate.now());

        assertThatThrownBy(() -> allocationService.createAllocation(request))
                .isInstanceOf(AllocationException.class)
                .hasMessageContaining("exceeds the 100% limit");
    }

    @Test
    void releasedAllocations_areExcludedFromTheTotal() {
        // A RELEASED allocation should not count towards the 100% cap for a new allocation.
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(projectRepository.findById(20L)).thenReturn(Optional.of(projectB));
        when(allocationRepository.findByEmployeeIdAndStatus(1L, AllocationStatus.ACTIVE))
                .thenReturn(List.of()); // released allocations are never returned by this status-filtered query
        when(allocationRepository.save(any(Allocation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AllocationRequest request = new AllocationRequest();
        request.setEmployeeId(1L);
        request.setProjectId(20L);
        request.setAllocationPercentage(90.0);
        request.setStartDate(LocalDate.now());

        allocationService.createAllocation(request);
        // Should succeed without throwing, since there is no active competing allocation.
    }

    @Test
    void reallocation_excludesItsOwnCurrentPercentageFromTheRunningTotal() {
        // Employee has ONE active allocation of 60% (the one being edited). Increasing it to 80%
        // should be allowed since it does not stack with itself.
        Allocation beingEdited = buildAllocation(5L, employee, projectA, 60.0, AllocationStatus.ACTIVE);

        when(allocationRepository.findById(5L)).thenReturn(Optional.of(beingEdited));
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(projectA));
        when(allocationRepository.findByEmployeeIdAndStatus(1L, AllocationStatus.ACTIVE))
                .thenReturn(List.of(beingEdited));
        when(allocationRepository.save(any(Allocation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AllocationRequest request = new AllocationRequest();
        request.setEmployeeId(1L);
        request.setProjectId(10L);
        request.setAllocationPercentage(80.0);

        allocationService.reallocate(5L, request);
        // Should succeed - the allocation being replaced does not count against itself.
    }

    private Allocation buildAllocation(Long id, Employee employee, Project project, double percentage, AllocationStatus status) {
        Allocation allocation = new Allocation();
        allocation.setId(id);
        allocation.setEmployee(employee);
        allocation.setProject(project);
        allocation.setAllocationPercentage(percentage);
        allocation.setStatus(status);
        return allocation;
    }
}
