package com.legal.diary_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ClientRequest(
        @NotBlank(message = "Full name is required.") String fullName,
        @NotBlank(message = "NIC or passport is required.") String nicOrPassport,
        String phone,
        @Email(message = "Enter a valid email address.") String email,
        String address) {
}
