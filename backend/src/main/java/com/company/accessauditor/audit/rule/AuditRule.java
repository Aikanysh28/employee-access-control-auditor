package com.company.accessauditor.audit.rule;

import com.company.accessauditor.audit.engine.AuditContext;
import com.company.accessauditor.violation.entity.ViolationType;
import java.util.List;

/**
 * One check of the audit engine (Strategy). A rule only reads the context; recording, deduplication
 * and the violation lifecycle are handled by the engine and the violation module.
 */
public interface AuditRule {

    ViolationType getViolationType();

    List<ViolationResult> evaluate(AuditContext context);
}
