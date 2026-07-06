package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.erasm.dto.request.RejectRequest;
import com.erasm.dto.response.ResourceRequestResponse;
import com.erasm.entity.Project;
import com.erasm.entity.RequestStatus;
import com.erasm.entity.ResourceRequest;
import com.erasm.exception.InvalidRequestStateException;
import com.erasm.mapper.ResourceRequestMapper;
import com.erasm.repository.ProjectRepository;
import com.erasm.repository.ResourceRequestRepository;
import com.erasm.repository.SkillRepository;
import com.erasm.service.impl.ResourceRequestServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Verifies the DRAFT -> SUBMITTED -> UNDER_REVIEW -> APPROVED / REJECTED
 * approval workflow enforces valid state transitions only.
 */
@ExtendWith(MockitoExtension.class)
class ResourceRequestServiceImplTest {

    @Mock
    private ResourceRequestRepository resourceRequestRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private ResourceRequestMapper resourceRequestMapper;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private ResourceRequestServiceImpl resourceRequestService;

    private ResourceRequest draftRequest;

    @BeforeEach
    void setUp() {
        Project project = new Project();
        project.setId(1L);
        project.setName("Healthcare Portal");

        draftRequest = new ResourceRequest();
        draftRequest.setId(100L);
        draftRequest.setProject(project);
        draftRequest.setStatus(RequestStatus.DRAFT);
    }

    @Test
    void submitRequest_fromDraft_movesToSubmitted() {
        when(resourceRequestRepository.findById(100L)).thenReturn(Optional.of(draftRequest));
        when(resourceRequestRepository.save(any(ResourceRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(resourceRequestMapper.toResponse(any(ResourceRequest.class))).thenAnswer(inv -> {
            ResourceRequest rr = inv.getArgument(0);
            ResourceRequestResponse response = new ResourceRequestResponse();
            response.setId(rr.getId());
            response.setStatus(rr.getStatus().name());
            return response;
        });

        ResourceRequestResponse response = resourceRequestService.submitRequest(100L);

        assertThat(response.getStatus()).isEqualTo("SUBMITTED");
    }

    @Test
    void approveRequest_whileStillDraft_isRejectedWithInvalidState() {
        // A request cannot jump straight from DRAFT to APPROVED - it must go through
        // SUBMITTED and UNDER_REVIEW first.
        when(resourceRequestRepository.findById(100L)).thenReturn(Optional.of(draftRequest));

        assertThatThrownBy(() -> resourceRequestService.approveRequest(100L))
                .isInstanceOf(InvalidRequestStateException.class)
                .hasMessageContaining("UNDER_REVIEW");
    }

    @Test
    void rejectRequest_whenUnderReview_recordsReasonAndMovesToRejected() {
        draftRequest.setStatus(RequestStatus.UNDER_REVIEW);
        when(resourceRequestRepository.findById(100L)).thenReturn(Optional.of(draftRequest));
        when(resourceRequestRepository.save(any(ResourceRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(resourceRequestMapper.toResponse(any(ResourceRequest.class))).thenAnswer(inv -> {
            ResourceRequest rr = inv.getArgument(0);
            ResourceRequestResponse response = new ResourceRequestResponse();
            response.setId(rr.getId());
            response.setStatus(rr.getStatus().name());
            response.setRejectionReason(rr.getRejectionReason());
            return response;
        });

        RejectRequest reject = new RejectRequest();
        reject.setReason("No bench availability for the requested skill set");

        ResourceRequestResponse response = resourceRequestService.rejectRequest(100L, reject);

        assertThat(response.getStatus()).isEqualTo("REJECTED");
        assertThat(response.getRejectionReason()).isEqualTo("No bench availability for the requested skill set");
    }
}
