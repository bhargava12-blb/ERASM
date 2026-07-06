package com.erasm.service;

import com.erasm.dto.request.RejectRequest;
import com.erasm.dto.request.ResourceRequestRequest;
import com.erasm.dto.response.ResourceRequestResponse;
import java.util.List;

public interface ResourceRequestService {

    ResourceRequestResponse createRequest(ResourceRequestRequest request);

    List<ResourceRequestResponse> getAllRequests();

    ResourceRequestResponse getRequestById(Long id);

    /** Delivery Manager: DRAFT -> SUBMITTED */
    ResourceRequestResponse submitRequest(Long id);

    /** Resource Manager: SUBMITTED -> UNDER_REVIEW */
    ResourceRequestResponse startReview(Long id);

    /** Resource Manager: UNDER_REVIEW -> APPROVED */
    ResourceRequestResponse approveRequest(Long id);

    /** Resource Manager: UNDER_REVIEW -> REJECTED */
    ResourceRequestResponse rejectRequest(Long id, RejectRequest request);
}
