package com.legal.diary_backend.controller;

import com.legal.diary_backend.dto.ActivityHistoryResponse;
import com.legal.diary_backend.security.AuthenticatedUser;
import com.legal.diary_backend.service.ActivityHistoryService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ActivityHistoryController {

    private final ActivityHistoryService activityHistoryService;

    public ActivityHistoryController(ActivityHistoryService activityHistoryService) {
        this.activityHistoryService = activityHistoryService;
    }

    @GetMapping("/activity")
    public List<ActivityHistoryResponse> listActivity(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return activityHistoryService.listActivity(currentUser);
    }

    @GetMapping("/cases/{caseId}/activity")
    public List<ActivityHistoryResponse> listCaseActivity(
            @PathVariable Long caseId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return activityHistoryService.listCaseActivity(caseId, currentUser);
    }
}
