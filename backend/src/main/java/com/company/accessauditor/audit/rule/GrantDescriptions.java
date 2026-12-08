package com.company.accessauditor.audit.rule;

import com.company.accessauditor.access.dto.AssignmentType;
import com.company.accessauditor.access.dto.EffectivePermission;
import java.util.stream.Collectors;

final class GrantDescriptions {

    private GrantDescriptions() {
    }

    /**
     * For example: "granted by role 'Finance Clerk', directly".
     */
    static String grantedBy(EffectivePermission permission) {
        return permission.sources().stream()
                .map(source -> source.source() == AssignmentType.ROLE
                        ? "by role '" + source.roleName() + "'"
                        : "directly")
                .distinct()
                .collect(Collectors.joining(", ", "granted ", ""));
    }
}
