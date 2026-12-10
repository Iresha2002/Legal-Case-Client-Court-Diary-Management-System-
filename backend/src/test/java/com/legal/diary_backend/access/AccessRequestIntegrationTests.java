package com.legal.diary_backend.access;

import com.legal.diary_backend.entity.CaseAssignment;
import com.legal.diary_backend.entity.Client;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.Role;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.repository.AccessRequestRepository;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.ClientRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccessRequestIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ClientRepository clientRepository;
    @Autowired private LegalCaseRepository legalCaseRepository;
    @Autowired private CaseAssignmentRepository caseAssignmentRepository;
    @Autowired private AccessRequestRepository accessRequestRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/access-requests/mine"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void juniorCanRequestAccessAndOwnerCanApproveGrantingSupportAssignment() throws Exception {
        User owner = createUser("Junior Lawyer");
        User requester = createUser("Junior Lawyer");
        User outsider = createUser("Junior Lawyer");
        LegalCase targetCase = createAssignedCase(owner);

        String ownerToken = bearer(owner, AppRole.JUNIOR_LAWYER);
        String requesterToken = bearer(requester, AppRole.JUNIOR_LAWYER);
        String outsiderToken = bearer(outsider, AppRole.JUNIOR_LAWYER);

        String body = """
                {
                  "caseId": %d,
                  "requestedAccess": "Case access",
                  "reason": "Need to cover tomorrow's mention while lead lawyer is away."
                }
                """.formatted(targetCase.getId());

        mockMvc.perform(post("/api/v1/access-requests")
                        .header("Authorization", requesterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caseNumber").value(targetCase.getCaseNumber()))
                .andExpect(jsonPath("$.status").value("Pending"))
                .andExpect(jsonPath("$.requestedBy").value(requester.getName()));

        mockMvc.perform(get("/api/v1/access-requests/mine")
                        .header("Authorization", requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/access-requests/incoming")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        Long requestId = accessRequestRepository.findByRequester_IdOrderByCreatedAtDescIdDesc(requester.getId())
                .get(0).getId();

        // Outsider cannot decide a request for a case they are not assigned to
        mockMvc.perform(patch("/api/v1/access-requests/" + requestId)
                        .header("Authorization", outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Approved\"}"))
                .andExpect(status().isForbidden());

        // Owner approves -> requester gets support assignment on targetCase
        mockMvc.perform(patch("/api/v1/access-requests/" + requestId)
                        .header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Approved"));

        assertThat(caseAssignmentRepository.existsByLegalCase_IdAndUser_Id(targetCase.getId(), requester.getId()))
                .isTrue();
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
