package com.legal.diary_backend.client;

import com.legal.diary_backend.entity.Client;
import com.legal.diary_backend.repository.ClientRepository;
import com.legal.diary_backend.security.AppRole;
import com.legal.diary_backend.security.JwtService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClientIntegrationTests {

    private static final String CLIENTS_URL = "/api/v1/clients";

    @Autowired private MockMvc mockMvc;
    @Autowired private ClientRepository clientRepository;
    @Autowired private JwtService jwtService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get(CLIENTS_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createAndFetchClientSucceeds() throws Exception {
        String token = bearerToken();
        String nic = uniqueNic();

        String body = """
                {
                  "fullName": "Nimal Perera",
                  "nicOrPassport": "%s",
                  "phone": "+94 77 234 5678",
                  "email": "nimal.perera@email.lk",
                  "address": "42, Ward Place, Colombo 07"
                }
                """.formatted(nic);

        mockMvc.perform(post(CLIENTS_URL)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.fullName").value("Nimal Perera"))
                .andExpect(jsonPath("$.nicOrPassport").value(nic));

        mockMvc.perform(get(CLIENTS_URL)
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nicOrPassport", hasItem(nic)));
    }

    @Test
    void duplicateNicReturns409() throws Exception {
        String nic = uniqueNic();
        clientRepository.save(new Client("Existing Client", nic));

        String body = """
                {
                  "fullName": "Another Client",
                  "nicOrPassport": "%s"
                }
                """.formatted(nic);

        mockMvc.perform(post(CLIENTS_URL)
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void updateClientSucceeds() throws Exception {
        Client saved = clientRepository.save(new Client("Old Name", uniqueNic()));
        String updatedNic = uniqueNic();

        String body = """
                {
                  "fullName": "Updated Name",
                  "nicOrPassport": "%s",
                  "phone": "+94 71 999 8888",
                  "email": "updated@email.lk",
                  "address": "10, Galle Road, Colombo 03"
                }
                """.formatted(updatedNic);

        mockMvc.perform(put(CLIENTS_URL + "/" + saved.getId())
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Name"))
                .andExpect(jsonPath("$.nicOrPassport").value(updatedNic));
    }

    @Test
    void missingClientReturns404() throws Exception {
        mockMvc.perform(get(CLIENTS_URL + "/999999")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void invalidPayloadReturns400() throws Exception {
        String body = """
                {
                  "fullName": "",
                  "nicOrPassport": "",
                  "email": "not-an-email"
                }
                """;

        mockMvc.perform(post(CLIENTS_URL)
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private String bearerToken() {
        return "Bearer " + jwtService.createToken(1L, AppRole.JUNIOR_LAWYER).token();
    }

    private String uniqueNic() {
        return "NIC-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
