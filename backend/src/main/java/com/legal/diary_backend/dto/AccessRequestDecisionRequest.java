package com.legal.diary_backend.dto;

import jakarta.validation.constraints.NotBlank;

public record AccessRequestDecisionRequest(
        @NotBlank String status
) {
}
