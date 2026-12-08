package com.company.accessauditor.violation.repository;

import com.company.accessauditor.violation.entity.ViolationStatusChange;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ViolationStatusChangeRepository extends Repository<ViolationStatusChange, UUID> {

    ViolationStatusChange save(ViolationStatusChange change);

    <S extends ViolationStatusChange> List<S> saveAll(Iterable<S> changes);

    List<ViolationStatusChange> findByViolationIdOrderByChangedAtAsc(UUID violationId);
}
