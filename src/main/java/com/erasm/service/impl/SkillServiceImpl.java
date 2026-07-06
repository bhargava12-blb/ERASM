package com.erasm.service.impl;

import com.erasm.dto.request.SkillRequest;
import com.erasm.dto.response.SkillResponse;
import com.erasm.entity.Skill;
import com.erasm.exception.DuplicateResourceException;
import com.erasm.exception.SkillNotFoundException;
import com.erasm.mapper.SkillMapper;
import com.erasm.repository.SkillRepository;
import com.erasm.service.AuditLogService;
import com.erasm.service.SkillService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SkillServiceImpl implements SkillService {

    private static final Logger logger = LoggerFactory.getLogger(SkillServiceImpl.class);

    private final SkillRepository skillRepository;
    private final SkillMapper skillMapper;
    private final AuditLogService auditLogService;

    public SkillServiceImpl(SkillRepository skillRepository, SkillMapper skillMapper, AuditLogService auditLogService) {
        this.skillRepository = skillRepository;
        this.skillMapper = skillMapper;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public SkillResponse addSkill(SkillRequest request) {
        if (skillRepository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException("Skill '" + request.getName() + "' already exists");
        }
        Skill skill = new Skill(request.getName());
        Skill saved = skillRepository.save(skill);
        logger.info("New skill added to catalog");
        auditLogService.log("CREATE", "Skill", saved.getId(), "Skill created: " + saved.getName());
        return skillMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public SkillResponse updateSkill(Long id, SkillRequest request) {
        Skill skill = findSkillOrThrow(id);

        if (!skill.getName().equalsIgnoreCase(request.getName())
                && skillRepository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException("Skill '" + request.getName() + "' already exists");
        }

        skill.setName(request.getName());
        Skill updated = skillRepository.save(skill);
        logger.info("Skill updated");
        auditLogService.log("UPDATE", "Skill", id, "Skill renamed to " + updated.getName());
        return skillMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void deleteSkill(Long id) {
        Skill skill = findSkillOrThrow(id);
        skillRepository.delete(skill);
        logger.info("Skill deleted");
        auditLogService.log("DELETE", "Skill", id, "Skill deleted: " + skill.getName());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SkillResponse> getAllSkills() {
        return skillRepository.findAll().stream().map(skillMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SkillResponse getSkillById(Long id) {
        return skillMapper.toResponse(findSkillOrThrow(id));
    }

    private Skill findSkillOrThrow(Long id) {
        return skillRepository.findById(id)
                .orElseThrow(() -> new SkillNotFoundException("No skill found with id " + id));
    }
}
