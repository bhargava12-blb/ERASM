package com.erasm.controller;

import com.erasm.dto.request.RejectRequest;
import com.erasm.dto.request.ResourceRequestRequest;
import com.erasm.dto.response.ResourceRequestResponse;
import com.erasm.service.ResourceRequestService;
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

/**
 * Module 5 & 6 - Resource Request Management and its Approval Workflow.
 *
 * Draft -> Submitted -> (Resource Manager Review) -> Approved / Rejected -> Allocated -> Completed
 */
@RestController
@RequestMapping("/resource-requests")
@Tag(name = "Resource Requests", description = "Raise and approve staffing requests for a project")
public class ResourceRequestController {

    private final ResourceRequestService resourceRequestService;

    public ResourceRequestController(ResourceRequestService resourceRequestService) {
        this.resourceRequestService = resourceRequestService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY_MANAGER')")
    @Operation(summary = "Create a resource request in DRAFT status")
    public ResponseEntity<ResourceRequestResponse> createRequest(@Valid @RequestBody ResourceRequestRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceRequestService.createRequest(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY_MANAGER','RESOURCE_MANAGER','AUDITOR')")
    @Operation(summary = "List all resource requests")
    public ResponseEntity<List<ResourceRequestResponse>> getAllRequests() {
        return ResponseEntity.ok(resourceRequestService.getAllRequests());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY_MANAGER','RESOURCE_MANAGER','AUDITOR')")
    @Operation(summary = "Get a single resource request by id")
    public ResponseEntity<ResourceRequestResponse> getRequestById(@PathVariable Long id) {
        return ResponseEntity.ok(resourceRequestService.getRequestById(id));
    }

    @PutMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY_MANAGER')")
    @Operation(summary = "Submit a draft resource request for review")
    public ResponseEntity<ResourceRequestResponse> submitRequest(@PathVariable Long id) {
        return ResponseEntity.ok(resourceRequestService.submitRequest(id));
    }

    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER')")
    @Operation(summary = "Resource Manager starts reviewing a submitted request")
    public ResponseEntity<ResourceRequestResponse> startReview(@PathVariable Long id) {
        return ResponseEntity.ok(resourceRequestService.startReview(id));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER')")
    @Operation(summary = "Resource Manager approves a resource request")
    public ResponseEntity<ResourceRequestResponse> approveRequest(@PathVariable Long id) {
        return ResponseEntity.ok(resourceRequestService.approveRequest(id));
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN','RESOURCE_MANAGER')")
    @Operation(summary = "Resource Manager rejects a resource request")
    public ResponseEntity<ResourceRequestResponse> rejectRequest(@PathVariable Long id, @Valid @RequestBody RejectRequest request) {
        return ResponseEntity.ok(resourceRequestService.rejectRequest(id, request));
    }
}
