package com.legal.diary_backend.dto;

import com.legal.diary_backend.entity.CaseAssignment;
import com.legal.diary_backend.entity.LegalCase;
import java.util.List;

public record CaseDetailResponse(
        Long id,
        String caseNumber,
        String caseType,
        String courtName,
        String judge,
        String courtRoom,
        String defendant,
        String status,
        String lifecycleStatus,
        Long clientId,
        String clientName,
        List<AssignedMember> assignments) {

    public record AssignedMember(Long userId, String name, String assignmentType) {
        public static AssignedMember from(CaseAssignment assignment) {
            return new AssignedMember(
                    assignment.getUser().getId(),
                    assignment.getUser().getName(),
                    assignment.getAssignmentType());
        }
    }

    public static CaseDetailResponse from(LegalCase legalCase, List<CaseAssignment> assignments) {
        return new CaseDetailResponse(
                legalCase.getId(),
                legalCase.getCaseNumber(),
                legalCase.getCaseType(),
                legalCase.getCourtName(),
                legalCase.getJudge(),
                legalCase.getCourtRoom(),
                legalCase.getDefendant(),
                legalCase.getStatus(),
                legalCase.getLifecycleStatus(),
                legalCase.getClient().getId(),
                legalCase.getClient().getFullName(),
                assignments.stream().map(AssignedMember::from).toList());
    }
}
