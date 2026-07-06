package com.erasm.service;

import com.erasm.dto.request.AllocationRequest;
import com.erasm.dto.response.AllocationResponse;
import java.util.List;

public interface AllocationService {

    AllocationResponse createAllocation(AllocationRequest request);

    AllocationResponse reallocate(Long id, AllocationRequest request);

    AllocationResponse releaseAllocation(Long id);

    List<AllocationResponse> getAllAllocations();

    List<AllocationResponse> getAllocationsByEmployee(Long employeeId);

    AllocationResponse getAllocationById(Long id);
}
