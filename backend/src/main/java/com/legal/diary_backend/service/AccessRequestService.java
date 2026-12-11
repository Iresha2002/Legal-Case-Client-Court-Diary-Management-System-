package com.legal.diary_backend.service;

import com.legal.diary_backend.dto.AccessRequestCreateRequest;
import com.legal.diary_backend.dto.AccessRequestDecisionRequest;
import com.legal.diary_backend.dto.AccessRequestResponse;
import com.legal.diary_backend.entity.AccessRequest;
import com.legal.diary_backend.entity.CaseAssignment;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.exception.ResourceNotFoundException;
import com.legal.diary_backend.repository.AccessRequestRepository;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AppRole;
import com.legal.diary_backend.security.AuthenticatedUser;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccessRequestService {

    private final AccessRequestRepository accessRequestRepository;
    private final LegalCaseRepository legalCaseRepository;
    private final CaseAssignmentRepository caseAssignmentRepository;
    private final UserRepository userRepository;
    private final CaseService caseService;
    private final ActivityHistoryService activityHistoryService;

    public AccessRequestService(
            AccessRequestRepository accessRequestRepository,
            LegalCaseRepository legalCaseRepository,
            CaseAssignmentRepository caseAssignmentRepository,
            UserRepository userRepository,
            CaseService caseService,
            ActivityHistoryService activityHistoryService
    ) {
        this.accessRequestRepository = accessRequestRepository;
        this.legalCaseRepository = legalCaseRepository;
        this.caseAssignmentRepository = caseAssignmentRepository;
        this.userRepository = userRepository;
        this.caseService = caseService;
        this.activityHistoryService = activityHistoryService;
    }

    @Transactional(readOnly = true)
    public List<AccessRequestResponse> listIncoming(AuthenticatedUser currentUser) {
        List<AccessRequest> requests;
        if (currentUser.role() == AppRole.SENIOR_LAWYER) {
            requests = accessRequestRepository.findAllByOrderByCreatedAtDescIdDesc();
        } else {
            List<Long> myCaseIds = caseAssignmentRepository.findByUser_Id(currentUser.userId()).stream()
                    .map(a -> a.getLegalCase().getId())
                    .distinct()
                    .toList();
            if (myCaseIds.isEmpty()) {
                return List.of();
            }
            requests = accessRequestRepository.findByLegalCase_IdInOrderByCreatedAtDescIdDesc(myCaseIds).stream()
                    .filter(ar -> !ar.getRequester().getId().equals(currentUser.userId()))
                    .toList();
        }
        return requests.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AccessRequestResponse> listMine(AuthenticatedUser currentUser) {
        return accessRequestRepository.findByRequester_IdOrderByCreatedAtDescIdDesc(currentUser.userId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AccessRequestResponse createRequest(AccessRequestCreateRequest request, AuthenticatedUser currentUser) {
        LegalCase legalCase = legalCaseRepository.findById(request.caseId())
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));

        if (caseAssignmentRepository.existsByLegalCase_IdAndUser_Id(legalCase.getId(), currentUser.userId())) {
            throw new IllegalArgumentException("You already have access to this case.");
        }
        if (accessRequestRepository.existsByLegalCase_IdAndRequester_IdAndStatus(
                legalCase.getId(), currentUser.userId(), "Pending")) {
            throw new IllegalArgumentException("You already have a pending access request for this case.");
        }

        User requester = userRepository.findById(currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        AccessRequest saved = accessRequestRepository.save(new AccessRequest(
                legalCase,
                requester,
                request.requestedAccess().trim(),
                request.reason().trim()
        ));
        return toResponse(saved);
    }

    @Transactional
    public AccessRequestResponse decideRequest(
            Long requestId,
            AccessRequestDecisionRequest request,
            AuthenticatedUser currentUser
    ) {
        AccessRequest ar = accessRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Access request not found."));

        caseService.verifyCaseAccess(ar.getLegalCase().getId(), currentUser);

        if (!"Pending".equals(ar.getStatus())) {
            throw new IllegalArgumentException("This access request has already been decided.");
        }

        String normalized = normalizeStatus(request.status());
        User decider = userRepository.findById(currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        ar.setStatus(normalized);
        ar.setDecidedBy(decider);
        ar.setDecidedAt(LocalDateTime.now());
        AccessRequest saved = accessRequestRepository.save(ar);

        if ("Approved".equals(normalized)
                && !caseAssignmentRepository.existsByLegalCase_IdAndUser_Id(
                        ar.getLegalCase().getId(), ar.getRequester().getId())) {
            caseAssignmentRepository.save(new CaseAssignment(ar.getLegalCase(), ar.getRequester(), "support"));
            activityHistoryService.record(
                    "edit",
                    ar.getRequester(),
                    ar.getLegalCase(),
                    null,
                    "Access Granted: " + ar.getRequestedAccess() + " by " + decider.getName());
        }

        return toResponse(saved);
    }

    private AccessRequestResponse toResponse(AccessRequest ar) {
        String assignedTo = caseAssignmentRepository.findByLegalCase_Id(ar.getLegalCase().getId()).stream()
                .findFirst()
                .map(a -> a.getUser().getName())
                .orElse("");
        return AccessRequestResponse.from(ar, assignedTo);
    }

    private static String normalizeStatus(String status) {
        if ("Approved".equalsIgnoreCase(status.trim())) {
            return "Approved";
        }
        if ("Rejected".equalsIgnoreCase(status.trim())) {
            return "Rejected";
        }
        throw new IllegalArgumentException("Status must be Approved or Rejected.");
    }
}
