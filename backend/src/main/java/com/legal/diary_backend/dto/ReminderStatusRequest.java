package com.legal.diary_backend.dto;

import jakarta.validation.constraints.NotBlank;

public record ReminderStatusRequest(
        @NotBlank String status
) {
}
