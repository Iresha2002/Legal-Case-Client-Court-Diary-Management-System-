package com.legal.diary_backend.activity;

import com.legal.diary_backend.entity.CaseAssignment;
import com.legal.diary_backend.entity.Client;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.Role;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.ClientRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.repository.RoleRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AppRole;
import com.legal.diary_backend.security.JwtService;
import com.legal.diary_backend.service.ActivityHistoryService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ActivityHistoryIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ActivityHistoryService activityHistoryService;
    @Autowired private ClientRepository clientRepository;
    @Autowired private LegalCaseRepository legalCaseRepository;
    @Autowired private CaseAssignmentRepository caseAssignmentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/activity"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void juniorSeesOwnActivityWhileSeniorSeesAllAndCaseActivityIsRestricted() throws Exception {
        User junior1 = createUser("Junior Lawyer");
        User junior2 = createUser("Junior Lawyer");
        User senior = createUser("Senior Lawyer");

        LegalCase case1 = createAssignedCase(junior1);
        LegalCase case2 = createAssignedCase(junior2);

        activityHistoryService.record("view", junior1, null, null, "Signed in");
        activityHistoryService.record("add", junior1, case1, null, "Added note on case 1");
        activityHistoryService.record("add", junior2, case2, null, "Added note on case 2");

        String token1 = bearer(junior1, AppRole.JUNIOR_LAWYER);
        String seniorToken = bearer(senior, AppRole.SENIOR_LAWYER);

        mockMvc.perform(get("/api/v1/activity").header("Authorization", token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].newValue", hasItem("Added note on case 1")))
                .andExpect(jsonPath("$[*].newValue", not(hasItem("Added note on case 2"))));

        mockMvc.perform(get("/api/v1/activity").header("Authorization", seniorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].newValue", hasItem("Added note on case 1")))
                .andExpect(jsonPath("$[*].newValue", hasItem("Added note on case 2")));

        mockMvc.perform(get("/api/v1/cases/" + case1.getId() + "/activity").header("Authorization", token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/cases/" + case2.getId() + "/activity").header("Authorization", token1))
                .andExpect(status().isForbidden());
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
