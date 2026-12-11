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
        String purpose,
        boolean assignedToMe,
        String assignedLawyer) {

    public static HearingResponse from(Hearing hearing) {
        return from(hearing, true, "", true);
    }

    public static HearingResponse from(
            Hearing hearing, boolean assignedToMe, String assignedLawyer, boolean includePurpose) {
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
                includePurpose ? hearing.getPurpose() : null,
                assignedToMe,
                assignedLawyer);
    }
}
