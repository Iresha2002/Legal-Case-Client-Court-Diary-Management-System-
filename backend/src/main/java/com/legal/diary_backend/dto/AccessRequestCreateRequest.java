package com.legal.diary_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AccessRequestCreateRequest(
        @NotNull Long caseId,
        @NotBlank String requestedAccess,
        @NotBlank String reason
) {
}
