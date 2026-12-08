package com.legal.diary_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CaseAssignmentRequest(
        @NotNull(message = "User ID is required.") Long userId,
        @NotBlank(message = "Assignment type is required.")
        @Pattern(regexp = "lead|support", message = "Assignment type must be 'lead' or 'support'.")
        String assignmentType) {
}
