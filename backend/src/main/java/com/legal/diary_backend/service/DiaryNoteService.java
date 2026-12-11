package com.legal.diary_backend.service;

import com.legal.diary_backend.dto.DiaryNoteRequest;
import com.legal.diary_backend.dto.DiaryNoteResponse;
import com.legal.diary_backend.entity.DiaryNote;
import com.legal.diary_backend.entity.Hearing;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.exception.ResourceNotFoundException;
import com.legal.diary_backend.repository.DiaryNoteRepository;
import com.legal.diary_backend.repository.HearingRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AuthenticatedUser;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiaryNoteService {

    private final DiaryNoteRepository diaryNoteRepository;
    private final LegalCaseRepository legalCaseRepository;
    private final HearingRepository hearingRepository;
    private final UserRepository userRepository;
    private final CaseService caseService;
    private final ActivityHistoryService activityHistoryService;

    public DiaryNoteService(
            DiaryNoteRepository diaryNoteRepository,
            LegalCaseRepository legalCaseRepository,
            HearingRepository hearingRepository,
            UserRepository userRepository,
            CaseService caseService,
            ActivityHistoryService activityHistoryService) {
        this.diaryNoteRepository = diaryNoteRepository;
        this.legalCaseRepository = legalCaseRepository;
        this.hearingRepository = hearingRepository;
        this.userRepository = userRepository;
        this.caseService = caseService;
        this.activityHistoryService = activityHistoryService;
    }

    @Transactional(readOnly = true)
    public List<DiaryNoteResponse> listNotesForCase(Long caseId, AuthenticatedUser currentUser) {
        findCaseOrThrow(caseId);
        caseService.verifyCaseAccess(caseId, currentUser);
        return diaryNoteRepository.findByLegalCase_IdOrderByCreatedAtDescIdDesc(caseId).stream()
                .map(DiaryNoteResponse::from)
                .toList();
    }

    @Transactional
    public DiaryNoteResponse createNote(Long caseId, DiaryNoteRequest request, AuthenticatedUser currentUser) {
        LegalCase legalCase = findCaseOrThrow(caseId);
        caseService.verifyCaseAccess(caseId, currentUser);

        User author = userRepository.findById(currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        DiaryNote note = new DiaryNote(legalCase, request.noteText().trim(), author);
        if (request.hearingId() != null) {
            Hearing hearing = hearingRepository.findById(request.hearingId())
                    .orElseThrow(() -> new ResourceNotFoundException("Hearing not found."));
            if (!hearing.getLegalCase().getId().equals(caseId)) {
                throw new IllegalArgumentException("Hearing does not belong to this case.");
            }
            note.setHearing(hearing);
        }

        DiaryNote saved = diaryNoteRepository.save(note);
        activityHistoryService.record(
                "add", author, legalCase, null, "Added diary note on " + legalCase.getCaseNumber());
        return DiaryNoteResponse.from(saved);
    }

    @Transactional
    public void deleteNote(Long id, AuthenticatedUser currentUser) {
        DiaryNote note = diaryNoteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Diary note not found."));
        caseService.verifyCaseAccess(note.getLegalCase().getId(), currentUser);
        diaryNoteRepository.delete(note);
    }

    private LegalCase findCaseOrThrow(Long caseId) {
        return legalCaseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
    }
}
