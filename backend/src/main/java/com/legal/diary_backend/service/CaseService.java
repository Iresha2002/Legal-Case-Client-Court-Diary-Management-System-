package com.legal.diary_backend.service;

import com.legal.diary_backend.dto.CaseAssignmentRequest;
import com.legal.diary_backend.dto.CaseDetailResponse;
import com.legal.diary_backend.dto.CaseRequest;
import com.legal.diary_backend.dto.CaseSummaryResponse;
import com.legal.diary_backend.entity.CaseAssignment;
import com.legal.diary_backend.entity.Client;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.exception.DuplicateCaseException;
import com.legal.diary_backend.exception.ResourceNotFoundException;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.ClientRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AppRole;
import com.legal.diary_backend.security.AuthenticatedUser;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CaseService {

    private final LegalCaseRepository legalCaseRepository;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final CaseAssignmentRepository caseAssignmentRepository;
    private final ActivityHistoryService activityHistoryService;

    public CaseService(
            LegalCaseRepository legalCaseRepository,
            ClientRepository clientRepository,
            UserRepository userRepository,
            CaseAssignmentRepository caseAssignmentRepository,
            ActivityHistoryService activityHistoryService) {
        this.legalCaseRepository = legalCaseRepository;
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
        this.caseAssignmentRepository = caseAssignmentRepository;
        this.activityHistoryService = activityHistoryService;
    }

    @Transactional(readOnly = true)
    public List<CaseSummaryResponse> listCases(AuthenticatedUser currentUser) {
        List<LegalCase> allCases = legalCaseRepository.findAll();
        if (isSeniorLawyer(currentUser)) {
            return allCases.stream().map(CaseSummaryResponse::full).toList();
        }

        Set<Long> myCaseIds = caseAssignmentRepository.findByUser_Id(currentUser.userId()).stream()
                .map(assignment -> assignment.getLegalCase().getId())
                .collect(Collectors.toSet());

        return allCases.stream()
                .map(legalCase -> myCaseIds.contains(legalCase.getId())
                        ? CaseSummaryResponse.full(legalCase)
                        : CaseSummaryResponse.restricted(legalCase))
                .toList();
    }

    @Transactional(readOnly = true)
    public CaseDetailResponse getCase(Long id, AuthenticatedUser currentUser) {
        LegalCase legalCase = findCaseOrThrow(id);
        verifyCaseAccess(id, currentUser);
        List<CaseAssignment> assignments = caseAssignmentRepository.findByLegalCase_Id(id);
        return CaseDetailResponse.from(legalCase, assignments);
    }

    @Transactional
    public CaseDetailResponse createCase(CaseRequest request, AuthenticatedUser currentUser) {
        String normalizedNumber = request.caseNumber().trim();
        if (legalCaseRepository.findByCaseNumber(normalizedNumber).isPresent()) {
            throw new DuplicateCaseException("A case with this case number already exists.");
        }

        Client client = findClientOrThrow(request.clientId());
        LegalCase legalCase = new LegalCase(
                normalizedNumber,
                request.caseType().trim(),
                request.courtName().trim(),
                request.status(),
                request.lifecycleStatus(),
                client);
        applyOptionalFields(legalCase, request);
        LegalCase saved = legalCaseRepository.save(legalCase);

        Long leadUserId = request.leadLawyerId() != null ? request.leadLawyerId() : currentUser.userId();
        User leadLawyer = findUserOrThrow(leadUserId);
        CaseAssignment leadAssignment = caseAssignmentRepository.save(new CaseAssignment(saved, leadLawyer, "lead"));
        activityHistoryService.recordForUserId(
                "add", currentUser.userId(), saved, null, "Created case " + saved.getCaseNumber());

        return CaseDetailResponse.from(saved, List.of(leadAssignment));
    }

    @Transactional
    public CaseDetailResponse updateCase(Long id, CaseRequest request, AuthenticatedUser currentUser) {
        LegalCase legalCase = findCaseOrThrow(id);
        verifyCaseAccess(id, currentUser);

        String normalizedNumber = request.caseNumber().trim();
        legalCaseRepository.findByCaseNumber(normalizedNumber)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateCaseException("A case with this case number already exists.");
                });

        Client client = findClientOrThrow(request.clientId());
        legalCase.setCaseNumber(normalizedNumber);
        legalCase.setCaseType(request.caseType().trim());
        legalCase.setCourtName(request.courtName().trim());
        legalCase.setStatus(request.status());
        legalCase.setLifecycleStatus(request.lifecycleStatus());
        legalCase.setClient(client);
        applyOptionalFields(legalCase, request);

        LegalCase saved = legalCaseRepository.save(legalCase);
        activityHistoryService.recordForUserId(
                "edit", currentUser.userId(), saved, null, "Updated case " + saved.getCaseNumber());
        List<CaseAssignment> assignments = caseAssignmentRepository.findByLegalCase_Id(id);
        return CaseDetailResponse.from(saved, assignments);
    }

    @Transactional
    public CaseDetailResponse assignLawyer(
            Long caseId, CaseAssignmentRequest request, AuthenticatedUser currentUser) {
        LegalCase legalCase = findCaseOrThrow(caseId);
        verifyCaseAccess(caseId, currentUser);

        User user = findUserOrThrow(request.userId());
        List<CaseAssignment> existing = caseAssignmentRepository.findByLegalCase_Id(caseId);

        CaseAssignment target = existing.stream()
                .filter(assignment -> assignment.getUser().getId().equals(user.getId()))
                .findFirst()
                .orElse(null);

        if (target != null) {
            target.setAssignmentType(request.assignmentType());
            caseAssignmentRepository.save(target);
        } else {
            caseAssignmentRepository.save(new CaseAssignment(legalCase, user, request.assignmentType()));
        }

        return CaseDetailResponse.from(legalCase, caseAssignmentRepository.findByLegalCase_Id(caseId));
    }

    public void verifyCaseAccess(Long caseId, AuthenticatedUser currentUser) {
        if (isSeniorLawyer(currentUser)) {
            return;
        }
        boolean assigned = caseAssignmentRepository.existsByLegalCase_IdAndUser_Id(caseId, currentUser.userId());
        if (!assigned) {
            throw new AccessDeniedException("You are not assigned to this case.");
        }
    }

    private boolean isSeniorLawyer(AuthenticatedUser currentUser) {
        return currentUser.role() == AppRole.SENIOR_LAWYER;
    }

    private LegalCase findCaseOrThrow(Long id) {
        return legalCaseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
    }

    private Client findClientOrThrow(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found."));
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    private void applyOptionalFields(LegalCase legalCase, CaseRequest request) {
        legalCase.setJudge(trimToNull(request.judge()));
        legalCase.setCourtRoom(trimToNull(request.courtRoom()));
        legalCase.setDefendant(trimToNull(request.defendant()));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
