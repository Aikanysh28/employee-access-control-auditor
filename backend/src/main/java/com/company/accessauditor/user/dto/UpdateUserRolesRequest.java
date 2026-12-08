package com.company.accessauditor.user.dto;

import com.company.accessauditor.user.entity.SystemRoleName;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record UpdateUserRolesRequest(@NotEmpty Set<@NotNull SystemRoleName> systemRoles) {
}
