package com.legal.diary_backend.reminder;

import com.legal.diary_backend.entity.CaseAssignment;
import com.legal.diary_backend.entity.Client;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.Role;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.ClientRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.repository.ReminderRepository;
import com.legal.diary_backend.repository.RoleRepository;
import com.legal.diary_backend.repository.UserRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReminderIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ClientRepository clientRepository;
    @Autowired private LegalCaseRepository legalCaseRepository;
    @Autowired private CaseAssignmentRepository caseAssignmentRepository;
    @Autowired private ReminderRepository reminderRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/reminders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCanCreateUpdateCompleteReopenAndDeleteOwnReminderAndOthersGet403() throws Exception {
        User junior1 = createUser("Junior Lawyer");
        User junior2 = createUser("Junior Lawyer");
        LegalCase myCase = createAssignedCase(junior1);

        String token1 = bearer(junior1, AppRole.JUNIOR_LAWYER);
        String token2 = bearer(junior2, AppRole.JUNIOR_LAWYER);

        String body = """
                {
                  "caseNumber": "%s",
                  "clientName": "Client",
                  "reminderType": "Client Meeting",
                  "title": "Prepare witness brief",
                  "reminderDate": "2026-12-28",
                  "reminderTime": "10:30:00",
                  "notes": "Bring signed affidavit"
                }
                """.formatted(myCase.getCaseNumber());

        mockMvc.perform(post("/api/v1/reminders")
                        .header("Authorization", token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caseNumber").value(myCase.getCaseNumber()))
                .andExpect(jsonPath("$.title").value("Prepare witness brief"))
                .andExpect(jsonPath("$.status").value("Upcoming"));

        mockMvc.perform(get("/api/v1/reminders").header("Authorization", token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Junior 2's list is empty
        mockMvc.perform(get("/api/v1/reminders").header("Authorization", token2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        Long reminderId = reminderRepository
                .findByUser_IdOrderByReminderDateAscReminderTimeAscIdDesc(junior1.getId())
                .get(0).getId();

        // Junior 2 cannot edit, complete, or delete Junior 1's reminder
        mockMvc.perform(patch("/api/v1/reminders/" + reminderId + "/status")
                        .header("Authorization", token2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Completed\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/reminders/" + reminderId).header("Authorization", token2))
                .andExpect(status().isForbidden());

        // Junior 1 updates, completes, reopens, and deletes
        String updateBody = """
                {
                  "caseNumber": "%s",
                  "clientName": "Client",
                  "reminderType": "Task",
                  "title": "Updated brief",
                  "reminderDate": "2026-12-29",
                  "reminderTime": "11:00:00",
                  "notes": "Updated notes"
                }
                """.formatted(myCase.getCaseNumber());

        mockMvc.perform(put("/api/v1/reminders/" + reminderId)
                        .header("Authorization", token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated brief"));

        mockMvc.perform(patch("/api/v1/reminders/" + reminderId + "/status")
                        .header("Authorization", token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Completed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Completed"));

        mockMvc.perform(patch("/api/v1/reminders/" + reminderId + "/status")
                        .header("Authorization", token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Upcoming\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Upcoming"));

        mockMvc.perform(delete("/api/v1/reminders/" + reminderId).header("Authorization", token1))
                .andExpect(status().isNoContent());
    }

    private LegalCase createAssignedCase(User lawyer) {
        Client client = clientRepository.save(new Client("Client", "NIC-" + UUID.randomUUID().toString().substring(0, 8)));
        LegalCase legalCase = legalCaseRepository.save(
                new LegalCase("LC-2026-" + UUID.randomUUID().toString().substring(0, 6),
                        "Civil", "Colombo District Court", "ongoing", "Active", client));
        caseAssignmentRepository.save(new CaseAssignment(legalCase, lawyer, "lead"));
        return legalCase;
    }

    private User createUser(String roleName) {
        Role role = roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(new Role(roleName)));
        String email = "user-" + UUID.randomUUID().toString().substring(0, 8) + "@lexis.test";
        return userRepository.save(new User("Test " + roleName, email, "hashed-password", role));
    }

    private String bearer(User user, AppRole role) {
        return "Bearer " + jwtService.createToken(user.getId(), role).token();
    }
}
