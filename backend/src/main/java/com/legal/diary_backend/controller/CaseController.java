package com.legal.diary_backend.controller;

import com.legal.diary_backend.dto.CaseAssignmentRequest;
import com.legal.diary_backend.dto.CaseDetailResponse;
import com.legal.diary_backend.dto.CaseRequest;
import com.legal.diary_backend.dto.CaseSummaryResponse;
import com.legal.diary_backend.security.AuthenticatedUser;
import com.legal.diary_backend.service.CaseService;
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
@RequestMapping("/api/v1/cases")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @GetMapping
    public List<CaseSummaryResponse> listCases(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return caseService.listCases(currentUser);
    }

    @GetMapping("/{id}")
    public CaseDetailResponse getCase(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return caseService.getCase(id, currentUser);
    }

    @PostMapping
    public ResponseEntity<CaseDetailResponse> createCase(
            @Valid @RequestBody CaseRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        CaseDetailResponse created = caseService.createCase(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public CaseDetailResponse updateCase(
            @PathVariable Long id,
            @Valid @RequestBody CaseRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return caseService.updateCase(id, request, currentUser);
    }

    @PostMapping("/{id}/assignments")
    public CaseDetailResponse assignLawyer(
            @PathVariable Long id,
            @Valid @RequestBody CaseAssignmentRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return caseService.assignLawyer(id, request, currentUser);
    }
}
