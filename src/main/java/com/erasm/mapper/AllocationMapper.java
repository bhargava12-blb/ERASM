package com.erasm.mapper;

import com.erasm.dto.response.AllocationResponse;
import com.erasm.entity.Allocation;
import org.springframework.stereotype.Component;

@Component
public class AllocationMapper {

    public AllocationResponse toResponse(Allocation allocation) {
        if (allocation == null) {
            return null;
        }
        AllocationResponse response = new AllocationResponse();
        response.setId(allocation.getId());
        response.setEmployeeId(allocation.getEmployee().getId());
        response.setEmployeeName(allocation.getEmployee().getName());
        response.setProjectId(allocation.getProject().getId());
        response.setProjectName(allocation.getProject().getName());
        response.setAllocationPercentage(allocation.getAllocationPercentage());
        response.setStartDate(allocation.getStartDate());
        response.setEndDate(allocation.getEndDate());
        response.setStatus(allocation.getStatus().name());
        return response;
    }
}
