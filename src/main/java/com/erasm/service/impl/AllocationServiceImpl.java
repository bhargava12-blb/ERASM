package com.erasm.service.impl;

import com.erasm.dto.request.AllocationRequest;
import com.erasm.dto.response.AllocationResponse;
import com.erasm.entity.Allocation;
import com.erasm.entity.AllocationStatus;
import com.erasm.entity.Employee;
import com.erasm.entity.Project;
import com.erasm.exception.AllocationException;
import com.erasm.exception.EmployeeNotFoundException;
import com.erasm.exception.ProjectNotFoundException;
import com.erasm.mapper.AllocationMapper;
import com.erasm.repository.AllocationRepository;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.ProjectRepository;
import com.erasm.service.AllocationService;
import com.erasm.service.AuditLogService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implements the resource allocation rules described in the specification:
 * an employee's total *active* allocation across all projects must never
 * exceed 100%. For example 60% + 40% is allowed, but 70% + 50% is not.
 */
@Service
public class AllocationServiceImpl implements AllocationService {

    private static final Logger logger = LoggerFactory.getLogger(AllocationServiceImpl.class);
    private static final double MAX_ALLOCATION_PERCENTAGE = 100.0;

    private final AllocationRepository allocationRepository;
    private final EmployeeRepository employeeRepository;
    private final ProjectRepository projectRepository;
    private final AllocationMapper allocationMapper;
    private final AuditLogService auditLogService;

    public AllocationServiceImpl(AllocationRepository allocationRepository,
                                  EmployeeRepository employeeRepository,
                                  ProjectRepository projectRepository,
                                  AllocationMapper allocationMapper,
                                  AuditLogService auditLogService) {
        this.allocationRepository = allocationRepository;
        this.employeeRepository = employeeRepository;
        this.projectRepository = projectRepository;
        this.allocationMapper = allocationMapper;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public AllocationResponse createAllocation(AllocationRequest request) {
        Employee employee = findEmployeeOrThrow(request.getEmployeeId());
        Project project = findProjectOrThrow(request.getProjectId());

        double currentTotal = currentActiveAllocationTotal(request.getEmployeeId(), null);
        validateTotalDoesNotExceedLimit(currentTotal, request.getAllocationPercentage(), employee.getName());

        Allocation allocation = new Allocation();
        allocation.setEmployee(employee);
        allocation.setProject(project);
        allocation.setAllocationPercentage(request.getAllocationPercentage());
        allocation.setStartDate(request.getStartDate());
        allocation.setEndDate(request.getEndDate());
        allocation.setStatus(AllocationStatus.ACTIVE);

        Allocation saved = allocationRepository.save(allocation);
        logger.info("Employee allocated to project");
        auditLogService.log("ALLOCATE", "Allocation", saved.getId(),
                employee.getName() + " allocated to " + project.getName() + " at " + request.getAllocationPercentage() + "%");
        return allocationMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public AllocationResponse reallocate(Long id, AllocationRequest request) {
        Allocation allocation = findAllocationOrThrow(id);
        Employee employee = findEmployeeOrThrow(request.getEmployeeId());
        Project project = findProjectOrThrow(request.getProjectId());

        // Exclude this allocation's own current percentage from the running total, since it is being replaced.
        double currentTotal = currentActiveAllocationTotal(request.getEmployeeId(), id);
        validateTotalDoesNotExceedLimit(currentTotal, request.getAllocationPercentage(), employee.getName());

        allocation.setEmployee(employee);
        allocation.setProject(project);
        allocation.setAllocationPercentage(request.getAllocationPercentage());
        allocation.setStartDate(request.getStartDate());
        allocation.setEndDate(request.getEndDate());

        Allocation updated = allocationRepository.save(allocation);
        logger.info("Employee allocation updated (reallocated)");
        auditLogService.log("REALLOCATE", "Allocation", id, "Allocation updated to " + request.getAllocationPercentage() + "%");
        return allocationMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public AllocationResponse releaseAllocation(Long id) {
        Allocation allocation = findAllocationOrThrow(id);
        allocation.setStatus(AllocationStatus.RELEASED);
        Allocation updated = allocationRepository.save(allocation);
        logger.info("Employee released from project allocation");
        auditLogService.log("RELEASE", "Allocation", id, "Employee released from project");
        return allocationMapper.toResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AllocationResponse> getAllAllocations() {
        return allocationRepository.findAll().stream().map(allocationMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AllocationResponse> getAllocationsByEmployee(Long employeeId) {
        findEmployeeOrThrow(employeeId);
        return allocationRepository.findByEmployeeId(employeeId).stream().map(allocationMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AllocationResponse getAllocationById(Long id) {
        return allocationMapper.toResponse(findAllocationOrThrow(id));
    }

    /**
     * Sums the allocation percentage of every ACTIVE allocation the employee currently holds,
     * optionally excluding one allocation id (used during reallocation so the record being
     * replaced doesn't count against itself).
     */
    private double currentActiveAllocationTotal(Long employeeId, Long excludeAllocationId) {
        return allocationRepository.findByEmployeeIdAndStatus(employeeId, AllocationStatus.ACTIVE).stream()
                .filter(a -> excludeAllocationId == null || !a.getId().equals(excludeAllocationId))
                .mapToDouble(Allocation::getAllocationPercentage)
                .sum();
    }

    private void validateTotalDoesNotExceedLimit(double currentTotal, double newPercentage, String employeeName) {
        double projectedTotal = currentTotal + newPercentage;
        if (projectedTotal > MAX_ALLOCATION_PERCENTAGE) {
            throw new AllocationException(String.format(
                    "Allocation rejected: %s is already allocated %.1f%%. Adding %.1f%% would bring the total to %.1f%%, which exceeds the 100%% limit.",
                    employeeName, currentTotal, newPercentage, projectedTotal));
        }
    }

    private Employee findEmployeeOrThrow(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("No employee found with id " + id));
    }

    private Project findProjectOrThrow(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException("No project found with id " + id));
    }

    private Allocation findAllocationOrThrow(Long id) {
        return allocationRepository.findById(id)
                .orElseThrow(() -> new AllocationException("No allocation found with id " + id));
    }
}
