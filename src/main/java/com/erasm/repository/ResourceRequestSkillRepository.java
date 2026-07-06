package com.erasm.repository;

import com.erasm.entity.ResourceRequestSkill;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ResourceRequestSkillRepository extends JpaRepository<ResourceRequestSkill, Long> {

    List<ResourceRequestSkill> findByResourceRequestId(Long resourceRequestId);
}
