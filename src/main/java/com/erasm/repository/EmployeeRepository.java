package com.erasm.repository;

import com.erasm.entity.Employee;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    /**
     * Checks whether the given employee id belongs to the user with the given email,
     * entirely as a single database query (a join under the hood). Used by
     * EmployeeSecurity for @PreAuthorize self-service checks - deliberately avoids
     * loading the full Employee entity and touching its lazy User relation, since
     * that lazy access would fail outside a transaction (security checks run before
     * the controller's @Transactional boundary even starts).
     */
    boolean existsByIdAndUser_EmailIgnoreCase(Long id, String email);
}
