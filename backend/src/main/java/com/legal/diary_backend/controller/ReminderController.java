package com.legal.diary_backend.controller;

import com.legal.diary_backend.dto.ReminderRequest;
import com.legal.diary_backend.dto.ReminderResponse;
import com.legal.diary_backend.dto.ReminderStatusRequest;
import com.legal.diary_backend.security.AuthenticatedUser;
import com.legal.diary_backend.service.ReminderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reminders")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    public List<ReminderResponse> listMine(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return reminderService.listMyReminders(currentUser);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReminderResponse create(
            @Valid @RequestBody ReminderRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return reminderService.createReminder(request, currentUser);
    }

    @PutMapping("/{id}")
    public ReminderResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ReminderRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return reminderService.updateReminder(id, request, currentUser);
    }

    @PatchMapping("/{id}/status")
    public ReminderResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody ReminderStatusRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return reminderService.updateStatus(id, request.status(), currentUser);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        reminderService.deleteReminder(id, currentUser);
    }
}
