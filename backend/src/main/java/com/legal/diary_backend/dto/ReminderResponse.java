package com.legal.diary_backend.dto;

import com.legal.diary_backend.entity.Reminder;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ReminderResponse(
        Long id,
        Long caseId,
        String caseNumber,
        String clientName,
        String reminderType,
        String title,
        LocalDate reminderDate,
        LocalTime reminderTime,
        String notes,
        String status,
        LocalDateTime createdAt
) {
    public static ReminderResponse from(Reminder r) {
        return new ReminderResponse(
                r.getId(),
                r.getLegalCase() != null ? r.getLegalCase().getId() : null,
                r.getLegalCase() != null ? r.getLegalCase().getCaseNumber() : "",
                r.getClientName() != null ? r.getClientName() : "",
                r.getReminderType(),
                r.getTitle(),
                r.getReminderDate(),
                r.getReminderTime(),
                r.getNotes() != null ? r.getNotes() : "",
                r.getStatus(),
                r.getCreatedAt()
        );
    }
}
