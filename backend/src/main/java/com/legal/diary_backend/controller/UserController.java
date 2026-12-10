package com.legal.diary_backend.controller;

import com.legal.diary_backend.dto.CreateUserRequest;
import com.legal.diary_backend.dto.UserResponse;
import com.legal.diary_backend.security.AuthenticatedUser;
import com.legal.diary_backend.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> listUsers() {
        return userService.listActiveUsers();
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        UserResponse created = userService.createUser(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
