package com.company.accessauditor.audit.service;

import java.util.UUID;

/**
 * Published when an audit run has been registered; handled after the registering transaction
 * commits.
 */
public record AuditStartedEvent(UUID auditRunId) {
}
