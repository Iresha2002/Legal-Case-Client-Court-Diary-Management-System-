package com.legal.diary_backend.dto;

import com.legal.diary_backend.entity.Document;
import java.time.LocalDateTime;

public record DocumentResponse(
        Long id,
        Long caseId,
        Long documentTypeId,
        String documentTypeName,
        String fileName,
        Long fileSize,
        Long uploadedById,
        String uploadedByName,
        LocalDateTime uploadedAt
) {
    public static DocumentResponse from(Document doc) {
        return new DocumentResponse(
                doc.getId(),
                doc.getLegalCase().getId(),
                doc.getDocumentType().getId(),
                doc.getDocumentType().getName(),
                doc.getFileName(),
                doc.getFileSize(),
                doc.getUploadedBy().getId(),
                doc.getUploadedBy().getName(),
                doc.getUploadedAt()
        );
    }
}
