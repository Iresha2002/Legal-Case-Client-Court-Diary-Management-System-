package com.legal.diary_backend.dto;

import com.legal.diary_backend.entity.Client;

public record ClientResponse(
        Long id,
        String fullName,
        String nicOrPassport,
        String phone,
        String email,
        String address) {

    public static ClientResponse from(Client client) {
        return new ClientResponse(
                client.getId(),
                client.getFullName(),
                client.getNicOrPassport(),
                client.getPhone(),
                client.getEmail(),
                client.getAddress());
    }
}
