package com.legal.diary_backend.dto;

import jakarta.validation.constraints.NotBlank;

public record DiaryNoteRequest(
        @NotBlank(message = "Note text is required.") String noteText,
        Long hearingId) {
}
