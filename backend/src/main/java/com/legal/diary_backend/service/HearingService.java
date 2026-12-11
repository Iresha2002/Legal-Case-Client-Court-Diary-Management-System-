package com.legal.diary_backend.service;

import com.legal.diary_backend.dto.HearingRequest;
import com.legal.diary_backend.dto.HearingResponse;
import com.legal.diary_backend.entity.Hearing;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.exception.ResourceNotFoundException;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.HearingRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.security.AppRole;
import com.legal.diary_backend.security.AuthenticatedUser;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HearingService {

    private final HearingRepository hearingRepository;
    private final LegalCaseRepository legalCaseRepository;
    private final CaseAssignmentRepository caseAssignmentRepository;
    private final CaseService caseService;

    public HearingService(
            HearingRepository hearingRepository,
            LegalCaseRepository legalCaseRepository,
            CaseAssignmentRepository caseAssignmentRepository,
            CaseService caseService) {
        this.hearingRepository = hearingRepository;
        this.legalCaseRepository = legalCaseRepository;
        this.caseAssignmentRepository = caseAssignmentRepository;
        this.caseService = caseService;
    }

    @Transactional(readOnly = true)
    public List<HearingResponse> listMyHearings(AuthenticatedUser currentUser) {
        List<Hearing> allHearings = hearingRepository.findAll().stream()
                .sorted(Comparator.comparing(Hearing::getHearingDate).thenComparing(Hearing::getHearingTime))
                .toList();

        Set<Long> myCaseIds = caseAssignmentRepository.findByUser_Id(currentUser.userId()).stream()
                .map(assignment -> assignment.getLegalCase().getId())
                .collect(Collectors.toSet());

        boolean isSenior = currentUser.role() == AppRole.SENIOR_LAWYER;
        return allHearings.stream()
                .map(hearing -> {
                    Long cId = hearing.getLegalCase().getId();
                    boolean assignedToMe = myCaseIds.contains(cId);
                    String assignedLawyer = caseAssignmentRepository.findByLegalCase_Id(cId).stream()
                            .findFirst()
                            .map(a -> a.getUser().getName())
                            .orElse("");
                    return HearingResponse.from(hearing, assignedToMe, assignedLawyer, assignedToMe || isSenior);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HearingResponse> listHearingsForCase(Long caseId, AuthenticatedUser currentUser) {
        findCaseOrThrow(caseId);
        caseService.verifyCaseAccess(caseId, currentUser);
        return hearingRepository.findByLegalCase_IdOrderByHearingDateAscHearingTimeAsc(caseId).stream()
                .map(HearingResponse::from)
                .toList();
    }

    @Transactional
    public HearingResponse createHearing(Long caseId, HearingRequest request, AuthenticatedUser currentUser) {
        LegalCase legalCase = findCaseOrThrow(caseId);
        caseService.verifyCaseAccess(caseId, currentUser);

        Hearing hearing = new Hearing(legalCase, request.hearingDate(), request.hearingTime());
        applyOptionalFields(hearing, request);
        return HearingResponse.from(hearingRepository.save(hearing));
    }

    @Transactional
    public HearingResponse updateHearing(Long id, HearingRequest request, AuthenticatedUser currentUser) {
        Hearing hearing = hearingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hearing not found."));
        caseService.verifyCaseAccess(hearing.getLegalCase().getId(), currentUser);

        hearing.setHearingDate(request.hearingDate());
        hearing.setHearingTime(request.hearingTime());
        applyOptionalFields(hearing, request);
        return HearingResponse.from(hearingRepository.save(hearing));
    }

    private LegalCase findCaseOrThrow(Long caseId) {
        return legalCaseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
    }

    private void applyOptionalFields(Hearing hearing, HearingRequest request) {
        hearing.setCourtRoomNo(trimToNull(request.courtRoomNo()));
        hearing.setJudge(trimToNull(request.judge()));
        hearing.setPurpose(trimToNull(request.purpose()));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
