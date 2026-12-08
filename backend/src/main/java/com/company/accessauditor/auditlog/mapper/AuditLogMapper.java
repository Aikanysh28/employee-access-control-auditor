package com.company.accessauditor.auditlog.mapper;

import com.company.accessauditor.auditlog.dto.AuditLogResponse;
import com.company.accessauditor.auditlog.entity.AuditLog;
import org.mapstruct.Mapper;

@Mapper
public interface AuditLogMapper {

    AuditLogResponse toResponse(AuditLog auditLog);
}
