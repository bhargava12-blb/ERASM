package com.erasm.controller;

import com.erasm.dto.request.AllocationRequest;
import com.erasm.dto.response.AllocationResponse;
import com.erasm.service.AllocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Module 7 - Resource Allocation. Enforces the 100% max-allocation business rule. */
@RestController
@RequestMapping("/allocations")
@Tag(name = "Resource Allocation", description = "Allocate, reallocate and release employees against projects")
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER')")
    @Operation(summary = "Allocate an employee to a project")
    public ResponseEntity<AllocationResponse> createAllocation(@Valid @RequestBody AllocationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(allocationService.createAllocation(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER')")
    @Operation(summary = "Reallocate (update) an existing allocation")
    public ResponseEntity<AllocationResponse> reallocate(@PathVariable Long id, @Valid @RequestBody AllocationRequest request) {
        return ResponseEntity.ok(allocationService.reallocate(id, request));
    }

    @PutMapping("/{id}/release")
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER')")
    @Operation(summary = "Release an employee from a project allocation")
    public ResponseEntity<AllocationResponse> releaseAllocation(@PathVariable Long id) {
        return ResponseEntity.ok(allocationService.releaseAllocation(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER','DELIVERY_MANAGER','AUDITOR')")
    @Operation(summary = "List all allocations")
    public ResponseEntity<List<AllocationResponse>> getAllAllocations() {
        return ResponseEntity.ok(allocationService.getAllAllocations());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER','DELIVERY_MANAGER','AUDITOR')")
    @Operation(summary = "Get a single allocation by id")
    public ResponseEntity<AllocationResponse> getAllocationById(@PathVariable Long id) {
        return ResponseEntity.ok(allocationService.getAllocationById(id));
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER','DELIVERY_MANAGER','AUDITOR') or @employeeSecurity.isSelf(#employeeId, authentication)")
    @Operation(summary = "List all allocations for a specific employee")
    public ResponseEntity<List<AllocationResponse>> getAllocationsByEmployee(@PathVariable Long employeeId) {
        return ResponseEntity.ok(allocationService.getAllocationsByEmployee(employeeId));
    }
}
