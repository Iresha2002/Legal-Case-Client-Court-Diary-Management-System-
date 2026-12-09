package com.legal.diary_backend.dto;

import com.legal.diary_backend.entity.DiaryNote;
import java.time.LocalDateTime;

public record DiaryNoteResponse(
        Long id,
        Long caseId,
        Long hearingId,
        String noteText,
        Long writtenById,
        String writtenByName,
        LocalDateTime createdAt) {

    public static DiaryNoteResponse from(DiaryNote note) {
        return new DiaryNoteResponse(
                note.getId(),
                note.getLegalCase().getId(),
                note.getHearing() != null ? note.getHearing().getId() : null,
                note.getNoteText(),
                note.getWrittenBy().getId(),
                note.getWrittenBy().getName(),
                note.getCreatedAt());
    }
}
