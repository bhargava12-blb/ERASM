package com.erasm.service;

import com.erasm.dto.request.SkillRequest;
import com.erasm.dto.response.SkillResponse;
import java.util.List;

public interface SkillService {

    SkillResponse addSkill(SkillRequest request);

    SkillResponse updateSkill(Long id, SkillRequest request);

    void deleteSkill(Long id);

    List<SkillResponse> getAllSkills();

    SkillResponse getSkillById(Long id);
}
