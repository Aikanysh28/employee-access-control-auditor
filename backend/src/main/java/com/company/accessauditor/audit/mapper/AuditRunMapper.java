package com.company.accessauditor.audit.mapper;

import com.company.accessauditor.audit.dto.AuditRunResponse;
import com.company.accessauditor.audit.dto.AuditStartResponse;
import com.company.accessauditor.audit.entity.AuditRun;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface AuditRunMapper {

    AuditRunResponse toResponse(AuditRun run);

    @Mapping(target = "auditId", source = "id")
    AuditStartResponse toStartResponse(AuditRun run);
}
