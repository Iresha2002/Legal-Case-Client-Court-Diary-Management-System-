package com.legal.diary_backend.dto;

import com.legal.diary_backend.entity.ActivityHistory;
import java.time.LocalDate;
import java.time.LocalTime;

public record ActivityHistoryResponse(
        Long id,
        String activity,
        Long userId,
        String userName,
        LocalDate date,
        LocalTime time,
        Long caseId,
        String caseNumber,
        String oldValue,
        String newValue
) {
    public static ActivityHistoryResponse from(ActivityHistory ah) {
        return new ActivityHistoryResponse(
                ah.getId(),
                ah.getActivity(),
                ah.getUser().getId(),
                ah.getUser().getName(),
                ah.getDate(),
                ah.getTime(),
                ah.getLegalCase() != null ? ah.getLegalCase().getId() : null,
                ah.getLegalCase() != null ? ah.getLegalCase().getCaseNumber() : null,
                ah.getOldValue(),
                ah.getNewValue()
        );
    }
}
