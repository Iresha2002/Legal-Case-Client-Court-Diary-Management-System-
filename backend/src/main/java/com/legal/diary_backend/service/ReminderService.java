package com.legal.diary_backend.service;

import com.legal.diary_backend.dto.ReminderRequest;
import com.legal.diary_backend.dto.ReminderResponse;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.Reminder;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.exception.ResourceNotFoundException;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.repository.ReminderRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AuthenticatedUser;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderService {

    private final ReminderRepository reminderRepository;
    private final LegalCaseRepository legalCaseRepository;
    private final UserRepository userRepository;
    private final CaseService caseService;

    public ReminderService(
            ReminderRepository reminderRepository,
            LegalCaseRepository legalCaseRepository,
            UserRepository userRepository,
            CaseService caseService
    ) {
        this.reminderRepository = reminderRepository;
        this.legalCaseRepository = legalCaseRepository;
        this.userRepository = userRepository;
        this.caseService = caseService;
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> listMyReminders(AuthenticatedUser currentUser) {
        return reminderRepository.findByUser_IdOrderByReminderDateAscReminderTimeAscIdDesc(currentUser.userId())
                .stream()
                .map(ReminderResponse::from)
                .toList();
    }

    @Transactional
    public ReminderResponse createReminder(ReminderRequest request, AuthenticatedUser currentUser) {
        User owner = userRepository.findById(currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        LegalCase legalCase = resolveCase(request, currentUser);

        Reminder saved = reminderRepository.save(new Reminder(
                owner,
                legalCase,
                trimToNull(request.clientName()),
                request.reminderType().trim(),
                request.title().trim(),
                request.reminderDate(),
                request.reminderTime(),
                trimToNull(request.notes())
        ));
        return ReminderResponse.from(saved);
    }

    @Transactional
    public ReminderResponse updateReminder(Long id, ReminderRequest request, AuthenticatedUser currentUser) {
        Reminder reminder = findOwnedReminder(id, currentUser);
        LegalCase legalCase = resolveCase(request, currentUser);

        reminder.setLegalCase(legalCase);
        reminder.setClientName(trimToNull(request.clientName()));
        reminder.setReminderType(request.reminderType().trim());
        reminder.setTitle(request.title().trim());
        reminder.setReminderDate(request.reminderDate());
        reminder.setReminderTime(request.reminderTime());
        reminder.setNotes(trimToNull(request.notes()));

        return ReminderResponse.from(reminderRepository.save(reminder));
    }

    @Transactional
    public ReminderResponse updateStatus(Long id, String status, AuthenticatedUser currentUser) {
        Reminder reminder = findOwnedReminder(id, currentUser);
        reminder.setStatus(normalizeStatus(status));
        return ReminderResponse.from(reminderRepository.save(reminder));
    }

    @Transactional
    public void deleteReminder(Long id, AuthenticatedUser currentUser) {
        Reminder reminder = findOwnedReminder(id, currentUser);
        reminderRepository.delete(reminder);
    }

    private Reminder findOwnedReminder(Long id, AuthenticatedUser currentUser) {
        Reminder reminder = reminderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found."));
        if (!reminder.getUser().getId().equals(currentUser.userId())) {
            throw new AccessDeniedException("You do not have permission to access this reminder.");
        }
        return reminder;
    }

    private LegalCase resolveCase(ReminderRequest request, AuthenticatedUser currentUser) {
        LegalCase legalCase = null;
        if (request.caseId() != null) {
            legalCase = legalCaseRepository.findById(request.caseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
        } else if (request.caseNumber() != null && !request.caseNumber().isBlank()) {
            legalCase = legalCaseRepository.findByCaseNumber(request.caseNumber().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
        }
        if (legalCase != null) {
            caseService.verifyCaseAccess(legalCase.getId(), currentUser);
        }
        return legalCase;
    }

    private static String normalizeStatus(String status) {
        if ("Completed".equalsIgnoreCase(status.trim())) {
            return "Completed";
        }
        if ("Upcoming".equalsIgnoreCase(status.trim())) {
            return "Upcoming";
        }
        throw new IllegalArgumentException("Status must be Upcoming or Completed.");
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
