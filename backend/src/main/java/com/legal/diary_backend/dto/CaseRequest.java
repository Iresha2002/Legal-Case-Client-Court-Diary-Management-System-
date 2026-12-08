package com.legal.diary_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CaseRequest(
        @NotBlank(message = "Case number is required.") String caseNumber,
        @NotBlank(message = "Case type is required.") String caseType,
        @NotBlank(message = "Court name is required.") String courtName,
        String judge,
        String courtRoom,
        String defendant,
        @NotBlank(message = "Status is required.")
        @Pattern(regexp = "ongoing|past", message = "Status must be 'ongoing' or 'past'.")
        String status,
        @NotBlank(message = "Lifecycle status is required.")
        @Pattern(regexp = "Draft|Filed|Active|Closed", message = "Lifecycle status must be Draft, Filed, Active, or Closed.")
        String lifecycleStatus,
        @NotNull(message = "Client is required.") Long clientId,
        Long leadLawyerId) {
}
