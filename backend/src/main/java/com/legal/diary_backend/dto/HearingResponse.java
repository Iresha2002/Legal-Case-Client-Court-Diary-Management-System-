package com.legal.diary_backend.dto;

import com.legal.diary_backend.entity.Hearing;
import com.legal.diary_backend.entity.LegalCase;
import java.time.LocalDate;
import java.time.LocalTime;

public record HearingResponse(
        Long id,
        Long caseId,
        String caseNumber,
        String courtName,
        String caseType,
        String caseStatus,
        LocalDate hearingDate,
        LocalTime hearingTime,
        String courtRoomNo,
        String judge,
        String purpose) {

    public static HearingResponse from(Hearing hearing) {
        LegalCase legalCase = hearing.getLegalCase();
        return new HearingResponse(
                hearing.getId(),
                legalCase.getId(),
                legalCase.getCaseNumber(),
                legalCase.getCourtName(),
                legalCase.getCaseType(),
                legalCase.getStatus(),
                hearing.getHearingDate(),
                hearing.getHearingTime(),
                hearing.getCourtRoomNo(),
                hearing.getJudge(),
                hearing.getPurpose());
    }
}
