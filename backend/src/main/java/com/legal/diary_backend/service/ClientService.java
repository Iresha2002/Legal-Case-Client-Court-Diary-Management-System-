package com.legal.diary_backend.service;

import com.legal.diary_backend.dto.ClientRequest;
import com.legal.diary_backend.dto.ClientResponse;
import com.legal.diary_backend.entity.Client;
import com.legal.diary_backend.exception.DuplicateClientException;
import com.legal.diary_backend.exception.ResourceNotFoundException;
import com.legal.diary_backend.repository.ClientRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientService {

    private final ClientRepository clientRepository;

    public ClientService(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    @Transactional(readOnly = true)
    public List<ClientResponse> listClients() {
        return clientRepository.findAll().stream()
                .map(ClientResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClientResponse getClient(Long id) {
        Client client = findClientOrThrow(id);
        return ClientResponse.from(client);
    }

    @Transactional
    public ClientResponse createClient(ClientRequest request) {
        String normalizedNic = request.nicOrPassport().trim();
        if (clientRepository.findByNicOrPassport(normalizedNic).isPresent()) {
            throw new DuplicateClientException("A client with this NIC or passport already exists.");
        }

        Client client = new Client(request.fullName().trim(), normalizedNic);
        applyOptionalFields(client, request);
        Client saved = clientRepository.save(client);
        return ClientResponse.from(saved);
    }

    @Transactional
    public ClientResponse updateClient(Long id, ClientRequest request) {
        Client client = findClientOrThrow(id);
        String normalizedNic = request.nicOrPassport().trim();

        clientRepository.findByNicOrPassport(normalizedNic)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateClientException("A client with this NIC or passport already exists.");
                });

        client.setFullName(request.fullName().trim());
        client.setNicOrPassport(normalizedNic);
        applyOptionalFields(client, request);
        Client saved = clientRepository.save(client);
        return ClientResponse.from(saved);
    }

    private Client findClientOrThrow(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found."));
    }

    private void applyOptionalFields(Client client, ClientRequest request) {
        client.setPhone(trimToNull(request.phone()));
        client.setEmail(trimToNull(request.email()));
        client.setAddress(trimToNull(request.address()));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
