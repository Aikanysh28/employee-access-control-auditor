package com.company.accessauditor.violation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ViolationCommentRequest(@NotBlank @Size(max = MAX_TEXT_LENGTH) String text) {

    public static final int MAX_TEXT_LENGTH = 2000;
}
