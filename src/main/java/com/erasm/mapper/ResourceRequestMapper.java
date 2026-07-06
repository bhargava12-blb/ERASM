package com.erasm.mapper;

import com.erasm.dto.response.RequiredSkillResponse;
import com.erasm.dto.response.ResourceRequestResponse;
import com.erasm.entity.ResourceRequest;
import com.erasm.entity.ResourceRequestSkill;
import org.springframework.stereotype.Component;

@Component
public class ResourceRequestMapper {

    public ResourceRequestResponse toResponse(ResourceRequest resourceRequest) {
        if (resourceRequest == null) {
            return null;
        }
        ResourceRequestResponse response = new ResourceRequestResponse();
        response.setId(resourceRequest.getId());
        response.setProjectId(resourceRequest.getProject().getId());
        response.setProjectName(resourceRequest.getProject().getName());
        response.setStatus(resourceRequest.getStatus().name());
        response.setRejectionReason(resourceRequest.getRejectionReason());
        response.setRequiredSkills(resourceRequest.getRequiredSkills().stream()
                .map(this::toRequiredSkillResponse)
                .toList());
        return response;
    }

    private RequiredSkillResponse toRequiredSkillResponse(ResourceRequestSkill requestSkill) {
        RequiredSkillResponse response = new RequiredSkillResponse();
        response.setSkillId(requestSkill.getSkill().getId());
        response.setSkillName(requestSkill.getSkill().getName());
        response.setRequiredCount(requestSkill.getRequiredCount());
        return response;
    }
}
