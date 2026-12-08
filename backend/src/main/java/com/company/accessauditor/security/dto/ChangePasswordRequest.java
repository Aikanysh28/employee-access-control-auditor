package com.company.accessauditor.security.dto;

import com.company.accessauditor.common.validation.PasswordConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank @Size(max = PasswordConstraints.MAX_LENGTH) String currentPassword,
        @NotBlank @Size(min = PasswordConstraints.MIN_LENGTH, max = PasswordConstraints.MAX_LENGTH)
        String newPassword) {

    @Override
    public String toString() {
        return "ChangePasswordRequest[***]";
    }
}
