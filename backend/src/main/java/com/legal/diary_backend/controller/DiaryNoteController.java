package com.legal.diary_backend.controller;

import com.legal.diary_backend.dto.DiaryNoteRequest;
import com.legal.diary_backend.dto.DiaryNoteResponse;
import com.legal.diary_backend.security.AuthenticatedUser;
import com.legal.diary_backend.service.DiaryNoteService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DiaryNoteController {

    private final DiaryNoteService diaryNoteService;

    public DiaryNoteController(DiaryNoteService diaryNoteService) {
        this.diaryNoteService = diaryNoteService;
    }

    @GetMapping("/cases/{caseId}/notes")
    public List<DiaryNoteResponse> listCaseNotes(
            @PathVariable Long caseId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return diaryNoteService.listNotesForCase(caseId, currentUser);
    }

    @PostMapping("/cases/{caseId}/notes")
    public ResponseEntity<DiaryNoteResponse> createNote(
            @PathVariable Long caseId,
            @Valid @RequestBody DiaryNoteRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        DiaryNoteResponse created = diaryNoteService.createNote(caseId, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/notes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        diaryNoteService.deleteNote(id, currentUser);
    }
}
