package com.legal.diary_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public record ReminderRequest(
        Long caseId,
        String caseNumber,
        String clientName,
        @NotBlank String reminderType,
        @NotBlank String title,
        @NotNull LocalDate reminderDate,
        @NotNull LocalTime reminderTime,
        String notes
) {
}
