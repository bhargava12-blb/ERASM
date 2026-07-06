package com.erasm.dto.request;

import com.erasm.entity.SkillLevel;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class EmployeeSkillRequest {

    @NotNull(message = "Skill id is required")
    private Long skillId;

    @NotNull(message = "Skill level is required")
    private SkillLevel level;

    @PositiveOrZero(message = "Experience years cannot be negative")
    private Integer experienceYears;

    public Long getSkillId() {
        return skillId;
    }

    public void setSkillId(Long skillId) {
        this.skillId = skillId;
    }

    public SkillLevel getLevel() {
        return level;
    }

    public void setLevel(SkillLevel level) {
        this.level = level;
    }

    public Integer getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(Integer experienceYears) {
        this.experienceYears = experienceYears;
    }
}
