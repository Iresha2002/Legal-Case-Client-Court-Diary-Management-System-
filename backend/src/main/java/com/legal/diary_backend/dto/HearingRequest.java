package com.legal.diary_backend.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public record HearingRequest(
        @NotNull(message = "Hearing date is required.") LocalDate hearingDate,
        @NotNull(message = "Hearing time is required.") LocalTime hearingTime,
        String courtRoomNo,
        String judge,
        String purpose) {
}
