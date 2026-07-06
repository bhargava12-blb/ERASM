package com.erasm.service.impl;

import com.erasm.dto.request.RejectRequest;
import com.erasm.dto.request.RequiredSkillRequest;
import com.erasm.dto.request.ResourceRequestRequest;
import com.erasm.dto.response.ResourceRequestResponse;
import com.erasm.entity.Project;
import com.erasm.entity.RequestStatus;
import com.erasm.entity.ResourceRequest;
import com.erasm.entity.ResourceRequestSkill;
import com.erasm.entity.Skill;
import com.erasm.exception.InvalidRequestStateException;
import com.erasm.exception.ProjectNotFoundException;
import com.erasm.exception.ResourceRequestNotFoundException;
import com.erasm.exception.SkillNotFoundException;
import com.erasm.mapper.ResourceRequestMapper;
import com.erasm.repository.ProjectRepository;
import com.erasm.repository.ResourceRequestRepository;
import com.erasm.repository.SkillRepository;
import com.erasm.service.AuditLogService;
import com.erasm.service.ResourceRequestService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceRequestServiceImpl implements ResourceRequestService {

    private static final Logger logger = LoggerFactory.getLogger(ResourceRequestServiceImpl.class);

    private final ResourceRequestRepository resourceRequestRepository;
    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;
    private final ResourceRequestMapper resourceRequestMapper;
    private final AuditLogService auditLogService;

    public ResourceRequestServiceImpl(ResourceRequestRepository resourceRequestRepository,
                                       ProjectRepository projectRepository,
                                       SkillRepository skillRepository,
                                       ResourceRequestMapper resourceRequestMapper,
                                       AuditLogService auditLogService) {
        this.resourceRequestRepository = resourceRequestRepository;
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.resourceRequestMapper = resourceRequestMapper;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public ResourceRequestResponse createRequest(ResourceRequestRequest request) {
        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new ProjectNotFoundException("No project found with id " + request.getProjectId()));

        ResourceRequest resourceRequest = new ResourceRequest();
        resourceRequest.setProject(project);
        resourceRequest.setStatus(RequestStatus.DRAFT);

        for (RequiredSkillRequest skillLine : request.getRequiredSkills()) {
            Skill skill = skillRepository.findById(skillLine.getSkillId())
                    .orElseThrow(() -> new SkillNotFoundException("No skill found with id " + skillLine.getSkillId()));

            ResourceRequestSkill requestSkill = new ResourceRequestSkill();
            requestSkill.setResourceRequest(resourceRequest);
            requestSkill.setSkill(skill);
            requestSkill.setRequiredCount(skillLine.getRequiredCount());
            resourceRequest.getRequiredSkills().add(requestSkill);
        }

        ResourceRequest saved = resourceRequestRepository.save(resourceRequest);
        logger.info("New resource request drafted for project");
        auditLogService.log("CREATE", "ResourceRequest", saved.getId(), "Resource request drafted for project: " + project.getName());
        return resourceRequestMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResourceRequestResponse> getAllRequests() {
        return resourceRequestRepository.findAll().stream().map(resourceRequestMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ResourceRequestResponse getRequestById(Long id) {
        return resourceRequestMapper.toResponse(findRequestOrThrow(id));
    }

    @Override
    @Transactional
    public ResourceRequestResponse submitRequest(Long id) {
        ResourceRequest resourceRequest = findRequestOrThrow(id);
        requireStatus(resourceRequest, RequestStatus.DRAFT, "submitted");
        resourceRequest.setStatus(RequestStatus.SUBMITTED);
        ResourceRequest updated = resourceRequestRepository.save(resourceRequest);
        logger.info("Resource request submitted for review");
        auditLogService.log("SUBMIT", "ResourceRequest", id, "Resource request submitted");
        return resourceRequestMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public ResourceRequestResponse startReview(Long id) {
        ResourceRequest resourceRequest = findRequestOrThrow(id);
        requireStatus(resourceRequest, RequestStatus.SUBMITTED, "moved to review");
        resourceRequest.setStatus(RequestStatus.UNDER_REVIEW);
        ResourceRequest updated = resourceRequestRepository.save(resourceRequest);
        logger.info("Resource request moved to review");
        auditLogService.log("REVIEW", "ResourceRequest", id, "Resource request under review");
        return resourceRequestMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public ResourceRequestResponse approveRequest(Long id) {
        ResourceRequest resourceRequest = findRequestOrThrow(id);
        requireStatus(resourceRequest, RequestStatus.UNDER_REVIEW, "approved");
        resourceRequest.setStatus(RequestStatus.APPROVED);
        ResourceRequest updated = resourceRequestRepository.save(resourceRequest);
        logger.info("Resource request approved");
        auditLogService.log("APPROVE", "ResourceRequest", id, "Resource request approved");
        return resourceRequestMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public ResourceRequestResponse rejectRequest(Long id, RejectRequest request) {
        ResourceRequest resourceRequest = findRequestOrThrow(id);
        requireStatus(resourceRequest, RequestStatus.UNDER_REVIEW, "rejected");
        resourceRequest.setStatus(RequestStatus.REJECTED);
        resourceRequest.setRejectionReason(request.getReason());
        ResourceRequest updated = resourceRequestRepository.save(resourceRequest);
        logger.info("Resource request rejected");
        auditLogService.log("REJECT", "ResourceRequest", id, "Resource request rejected: " + request.getReason());
        return resourceRequestMapper.toResponse(updated);
    }

    private void requireStatus(ResourceRequest resourceRequest, RequestStatus expected, String action) {
        if (resourceRequest.getStatus() != expected) {
            throw new InvalidRequestStateException(
                    "Request cannot be " + action + " because it is currently in " + resourceRequest.getStatus()
                            + " status. It must be in " + expected + " status first.");
        }
    }

    private ResourceRequest findRequestOrThrow(Long id) {
        return resourceRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceRequestNotFoundException("No resource request found with id " + id));
    }
}
