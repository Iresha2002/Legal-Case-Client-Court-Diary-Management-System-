package com.legal.diary_backend.note;

import com.legal.diary_backend.entity.CaseAssignment;
import com.legal.diary_backend.entity.Client;
import com.legal.diary_backend.entity.DiaryNote;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.Role;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.ClientRepository;
import com.legal.diary_backend.repository.DiaryNoteRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DiaryNoteIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ClientRepository clientRepository;
    @Autowired private LegalCaseRepository legalCaseRepository;
    @Autowired private CaseAssignmentRepository caseAssignmentRepository;
    @Autowired private DiaryNoteRepository diaryNoteRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/cases/1/notes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void assignedLawyerCanCreateListAndDeleteNote() throws Exception {
        User junior = createUser("Junior Lawyer");
        LegalCase myCase = createAssignedCase(junior);
        String token = bearer(junior, AppRole.JUNIOR_LAWYER);

        String body = """
                {
                  "noteText": "Client confirmed witness availability for next hearing."
                }
                """;

        mockMvc.perform(post("/api/v1/cases/" + myCase.getId() + "/notes")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caseId").value(myCase.getId()))
                .andExpect(jsonPath("$.noteText").value("Client confirmed witness availability for next hearing."))
                .andExpect(jsonPath("$.writtenById").value(junior.getId()));

        mockMvc.perform(get("/api/v1/cases/" + myCase.getId() + "/notes")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        DiaryNote saved = diaryNoteRepository.findByLegalCase_IdOrderByCreatedAtDescIdDesc(myCase.getId()).get(0);
        mockMvc.perform(delete("/api/v1/notes/" + saved.getId())
                        .header("Authorization", token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/cases/" + myCase.getId() + "/notes")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unassignedLawyerGets403WhileSeniorLawyerHasFullAccess() throws Exception {
        User junior1 = createUser("Junior Lawyer");
        User junior2 = createUser("Junior Lawyer");
        User senior = createUser("Senior Lawyer");

        LegalCase case2 = createAssignedCase(junior2);
        DiaryNote note2 = diaryNoteRepository.save(new DiaryNote(case2, "Private strategy note", junior2));

        String token1 = bearer(junior1, AppRole.JUNIOR_LAWYER);
        String seniorToken = bearer(senior, AppRole.SENIOR_LAWYER);

        mockMvc.perform(get("/api/v1/cases/" + case2.getId() + "/notes")
                        .header("Authorization", token1))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/cases/" + case2.getId() + "/notes")
                        .header("Authorization", token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"noteText\":\"Unauthorized note\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/notes/" + note2.getId())
                        .header("Authorization", token1))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/cases/" + case2.getId() + "/notes")
                        .header("Authorization", seniorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(delete("/api/v1/notes/" + note2.getId())
                        .header("Authorization", seniorToken))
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
