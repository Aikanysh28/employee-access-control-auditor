package com.company.accessauditor.security.dto;

import com.company.accessauditor.common.validation.PasswordConstraints;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = PasswordConstraints.MAX_LENGTH) String password) {

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
