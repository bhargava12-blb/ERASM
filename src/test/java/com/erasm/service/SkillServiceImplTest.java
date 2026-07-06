package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.erasm.dto.request.SkillRequest;
import com.erasm.dto.response.SkillResponse;
import com.erasm.entity.Skill;
import com.erasm.exception.DuplicateResourceException;
import com.erasm.exception.SkillNotFoundException;
import com.erasm.mapper.SkillMapper;
import com.erasm.repository.SkillRepository;
import com.erasm.service.impl.SkillServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SkillServiceImplTest {

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private SkillMapper skillMapper;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private SkillServiceImpl skillService;

    private Skill javaSkill;

    @BeforeEach
    void setUp() {
        javaSkill = new Skill("Java");
        javaSkill.setId(1L);
    }

    @Test
    void addSkill_withNewName_savesSuccessfully() {
        SkillRequest request = new SkillRequest();
        request.setName("Kubernetes");

        when(skillRepository.existsByNameIgnoreCase("Kubernetes")).thenReturn(false);
        when(skillRepository.save(any(Skill.class))).thenAnswer(invocation -> {
            Skill saved = invocation.getArgument(0);
            saved.setId(99L);
            return saved;
        });
        SkillResponse mappedResponse = new SkillResponse();
        mappedResponse.setId(99L);
        mappedResponse.setName("Kubernetes");
        when(skillMapper.toResponse(any(Skill.class))).thenReturn(mappedResponse);

        SkillResponse response = skillService.addSkill(request);

        assertThat(response.getName()).isEqualTo("Kubernetes");
        verify(skillRepository).save(any(Skill.class));
    }

    @Test
    void addSkill_withDuplicateName_throwsDuplicateResourceException() {
        SkillRequest request = new SkillRequest();
        request.setName("Java");

        when(skillRepository.existsByNameIgnoreCase("Java")).thenReturn(true);

        assertThatThrownBy(() -> skillService.addSkill(request))
                .isInstanceOf(DuplicateResourceException.class);

        verify(skillRepository, never()).save(any());
    }

    @Test
    void getSkillById_withUnknownId_throwsSkillNotFoundException() {
        when(skillRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> skillService.getSkillById(404L))
                .isInstanceOf(SkillNotFoundException.class);
    }

    @Test
    void deleteSkill_withExistingId_deletesSuccessfully() {
        when(skillRepository.findById(1L)).thenReturn(Optional.of(javaSkill));

        skillService.deleteSkill(1L);

        verify(skillRepository).delete(javaSkill);
    }
}
