package com.erasm.repository;

import com.erasm.entity.Allocation;
import com.erasm.entity.AllocationStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AllocationRepository extends JpaRepository<Allocation, Long> {

    List<Allocation> findByEmployeeId(Long employeeId);

    List<Allocation> findByEmployeeIdAndStatus(Long employeeId, AllocationStatus status);

    List<Allocation> findByProjectId(Long projectId);
}
