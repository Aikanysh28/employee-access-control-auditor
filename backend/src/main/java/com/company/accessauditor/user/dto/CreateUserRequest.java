package com.company.accessauditor.user.dto;

import com.company.accessauditor.common.validation.PasswordConstraints;
import com.company.accessauditor.user.entity.SystemRoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = PasswordConstraints.MIN_LENGTH, max = PasswordConstraints.MAX_LENGTH) String password,
        @NotEmpty Set<@NotNull SystemRoleName> systemRoles) {

    @Override
    public String toString() {
        return "CreateUserRequest[email=" + email + ", systemRoles=" + systemRoles + "]";
    }
}
