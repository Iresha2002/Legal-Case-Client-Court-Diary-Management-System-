package com.legal.diary_backend.controller;

import com.legal.diary_backend.dto.AccessRequestCreateRequest;
import com.legal.diary_backend.dto.AccessRequestDecisionRequest;
import com.legal.diary_backend.dto.AccessRequestResponse;
import com.legal.diary_backend.security.AuthenticatedUser;
import com.legal.diary_backend.service.AccessRequestService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/access-requests")
public class AccessRequestController {

    private final AccessRequestService accessRequestService;

    public AccessRequestController(AccessRequestService accessRequestService) {
        this.accessRequestService = accessRequestService;
    }

    @GetMapping("/incoming")
    public List<AccessRequestResponse> listIncoming(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return accessRequestService.listIncoming(currentUser);
    }

    @GetMapping("/mine")
    public List<AccessRequestResponse> listMine(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return accessRequestService.listMine(currentUser);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccessRequestResponse create(
            @Valid @RequestBody AccessRequestCreateRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return accessRequestService.createRequest(request, currentUser);
    }

    @PatchMapping("/{id}")
    public AccessRequestResponse decide(
            @PathVariable Long id,
            @Valid @RequestBody AccessRequestDecisionRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return accessRequestService.decideRequest(id, request, currentUser);
    }
}
