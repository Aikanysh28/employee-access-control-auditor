package com.company.accessauditor.violation.repository;

import com.company.accessauditor.violation.entity.ViolationComment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ViolationCommentRepository extends Repository<ViolationComment, UUID> {

    ViolationComment save(ViolationComment comment);

    List<ViolationComment> findByViolationIdOrderByCreatedAtAsc(UUID violationId);
}
