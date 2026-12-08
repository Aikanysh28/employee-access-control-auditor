package com.company.accessauditor.policy.mapper;

import com.company.accessauditor.permission.entity.Permission;
import com.company.accessauditor.policy.dto.PermissionRef;
import com.company.accessauditor.policy.dto.PolicyResponse;
import com.company.accessauditor.policy.dto.PolicySummaryResponse;
import com.company.accessauditor.policy.dto.SodRuleResponse;
import com.company.accessauditor.policy.entity.AccessPolicy;
import com.company.accessauditor.policy.entity.SodRule;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface PolicyMapper {

    @Mapping(target = "departmentId", source = "department.id")
    @Mapping(target = "departmentName", source = "department.name")
    PolicyResponse toResponse(AccessPolicy policy);

    @Mapping(target = "departmentId", source = "department.id")
    @Mapping(target = "departmentName", source = "department.name")
    PolicySummaryResponse toSummary(AccessPolicy policy);

    SodRuleResponse toResponse(SodRule rule);

    PermissionRef toRef(Permission permission);

    /**
     * Sorted by name so responses and audit snapshots are deterministic.
     */
    default List<PermissionRef> toSortedRefs(Set<Permission> permissions) {
        return permissions.stream()
                .map(this::toRef)
                .sorted(Comparator.comparing(PermissionRef::name))
                .toList();
    }
}
