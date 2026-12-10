package com.legal.diary_backend.dto;

import com.legal.diary_backend.service.PasswordService;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "Name is required.") String name,
        @NotBlank(message = "Email is required.")
        @Email(message = "Enter a valid email address.") String email,
        @NotNull(message = "Password is required.")
        @Size(min = PasswordService.MIN_LENGTH, message = PasswordService.TOO_SHORT_MESSAGE) String password,
        @NotBlank(message = "Role is required.") String role) {
}
