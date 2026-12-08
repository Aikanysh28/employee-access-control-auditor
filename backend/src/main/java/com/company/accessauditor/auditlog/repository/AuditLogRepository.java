package com.company.accessauditor.auditlog.repository;

import com.company.accessauditor.auditlog.entity.AuditLog;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

/**
 * Append-only access to the audit log: no update or delete methods are exposed.
 */
public interface AuditLogRepository extends Repository<AuditLog, UUID> {

    AuditLog save(AuditLog auditLog);

    Page<AuditLog> findAll(Specification<AuditLog> specification, Pageable pageable);
}
