package com.legal.diary_backend.controller;

import com.legal.diary_backend.dto.HearingRequest;
import com.legal.diary_backend.dto.HearingResponse;
import com.legal.diary_backend.security.AuthenticatedUser;
import com.legal.diary_backend.service.HearingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class HearingController {

    private final HearingService hearingService;

    public HearingController(HearingService hearingService) {
        this.hearingService = hearingService;
    }

    @GetMapping("/hearings")
    public List<HearingResponse> listMyHearings(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return hearingService.listMyHearings(currentUser);
    }

    @GetMapping("/cases/{caseId}/hearings")
    public List<HearingResponse> listCaseHearings(
            @PathVariable Long caseId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return hearingService.listHearingsForCase(caseId, currentUser);
    }

    @PostMapping("/cases/{caseId}/hearings")
    public ResponseEntity<HearingResponse> createHearing(
            @PathVariable Long caseId,
            @Valid @RequestBody HearingRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        HearingResponse created = hearingService.createHearing(caseId, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/hearings/{id}")
    public HearingResponse updateHearing(
            @PathVariable Long id,
            @Valid @RequestBody HearingRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return hearingService.updateHearing(id, request, currentUser);
    }
}
