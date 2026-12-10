package com.legal.diary_backend.dto;

import com.legal.diary_backend.entity.AccessRequest;
import java.time.LocalDateTime;

public record AccessRequestResponse(
        Long id,
        Long caseId,
        String caseNumber,
        Long requesterId,
        String requestedBy,
        String requesterRole,
        String assignedTo,
        String requestedAccess,
        String reason,
        String status,
        LocalDateTime createdAt,
        LocalDateTime decidedAt
) {
    public static AccessRequestResponse from(AccessRequest ar, String assignedTo) {
        return new AccessRequestResponse(
                ar.getId(),
                ar.getLegalCase().getId(),
                ar.getLegalCase().getCaseNumber(),
                ar.getRequester().getId(),
                ar.getRequester().getName(),
                ar.getRequester().getRole().getName(),
                assignedTo,
                ar.getRequestedAccess(),
                ar.getReason(),
                ar.getStatus(),
                ar.getCreatedAt(),
                ar.getDecidedAt()
        );
    }
}
