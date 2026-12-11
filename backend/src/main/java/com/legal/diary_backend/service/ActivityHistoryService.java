package com.legal.diary_backend.service;

import com.legal.diary_backend.dto.ActivityHistoryResponse;
import com.legal.diary_backend.entity.ActivityHistory;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.repository.ActivityHistoryRepository;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AppRole;
import com.legal.diary_backend.security.AuthenticatedUser;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityHistoryService {

    private final ActivityHistoryRepository activityHistoryRepository;
    private final UserRepository userRepository;
    private final CaseAssignmentRepository caseAssignmentRepository;

    public ActivityHistoryService(
            ActivityHistoryRepository activityHistoryRepository,
            UserRepository userRepository,
            CaseAssignmentRepository caseAssignmentRepository
    ) {
        this.activityHistoryRepository = activityHistoryRepository;
        this.userRepository = userRepository;
        this.caseAssignmentRepository = caseAssignmentRepository;
    }

    @Transactional
    public void record(String activity, User user, LegalCase legalCase, String oldValue, String newValue) {
        ActivityHistory entry = new ActivityHistory(activity, user, LocalDate.now(), LocalTime.now().withNano(0));
        entry.setLegalCase(legalCase);
        entry.setOldValue(oldValue);
        entry.setNewValue(newValue);
        activityHistoryRepository.save(entry);
    }

    @Transactional
    public void recordForUserId(
            String activity,
            Long userId,
            LegalCase legalCase,
            String oldValue,
            String newValue
    ) {
        userRepository.findById(userId)
                .ifPresent(user -> record(activity, user, legalCase, oldValue, newValue));
    }

    @Transactional(readOnly = true)
    public List<ActivityHistoryResponse> listActivity(AuthenticatedUser currentUser) {
        List<ActivityHistory> entries = currentUser.role() == AppRole.SENIOR_LAWYER
                ? activityHistoryRepository.findAllByOrderByDateDescTimeDescIdDesc()
                : activityHistoryRepository.findByUser_IdOrderByDateDescTimeDescIdDesc(currentUser.userId());
        return entries.stream().map(ActivityHistoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ActivityHistoryResponse> listCaseActivity(Long caseId, AuthenticatedUser currentUser) {
        if (currentUser.role() != AppRole.SENIOR_LAWYER
                && !caseAssignmentRepository.existsByLegalCase_IdAndUser_Id(caseId, currentUser.userId())) {
            throw new AccessDeniedException("You are not assigned to this case.");
        }
        return activityHistoryRepository.findByLegalCase_IdOrderByDateDescTimeDescIdDesc(caseId).stream()
                .map(ActivityHistoryResponse::from)
                .toList();
    }
}
