package com.legal.diary_backend.dto;

import com.legal.diary_backend.entity.LegalCase;

public record CaseSummaryResponse(
        Long id,
        String caseNumber,
        String caseType,
        String courtName,
        String status,
        String lifecycleStatus,
        boolean assignedToMe,
        Long clientId,
        String clientName) {

    public static CaseSummaryResponse full(LegalCase legalCase) {
        return new CaseSummaryResponse(
                legalCase.getId(),
                legalCase.getCaseNumber(),
                legalCase.getCaseType(),
                legalCase.getCourtName(),
                legalCase.getStatus(),
                legalCase.getLifecycleStatus(),
                true,
                legalCase.getClient().getId(),
                legalCase.getClient().getFullName());
    }

    public static CaseSummaryResponse restricted(LegalCase legalCase) {
        return new CaseSummaryResponse(
                legalCase.getId(),
                legalCase.getCaseNumber(),
                legalCase.getCaseType(),
                legalCase.getCourtName(),
                legalCase.getStatus(),
                legalCase.getLifecycleStatus(),
                false,
                null,
                null);
    }
}
