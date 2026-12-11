package com.legal.diary_backend.hearing;

import com.legal.diary_backend.entity.CaseAssignment;
import com.legal.diary_backend.entity.Client;
import com.legal.diary_backend.entity.Hearing;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.Role;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.ClientRepository;
import com.legal.diary_backend.repository.HearingRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.repository.RoleRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AppRole;
import com.legal.diary_backend.security.JwtService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HearingIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ClientRepository clientRepository;
    @Autowired private LegalCaseRepository legalCaseRepository;
    @Autowired private CaseAssignmentRepository caseAssignmentRepository;
    @Autowired private HearingRepository hearingRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/hearings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void assignedLawyerCanScheduleAndUpdateHearing() throws Exception {
        User junior = createUser("Junior Lawyer");
        LegalCase myCase = createAssignedCase(junior);
        String token = bearer(junior, AppRole.JUNIOR_LAWYER);

        String body = """
                {
                  "hearingDate": "2026-12-20",
                  "hearingTime": "09:30:00",
                  "courtRoomNo": "Court 03",
                  "judge": "Hon. A. Silva",
                  "purpose": "Initial mention"
                }
                """;

        mockMvc.perform(post("/api/v1/cases/" + myCase.getId() + "/hearings")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caseNumber").value(myCase.getCaseNumber()))
                .andExpect(jsonPath("$.courtRoomNo").value("Court 03"))
                .andExpect(jsonPath("$.purpose").value("Initial mention"));

        mockMvc.perform(get("/api/v1/cases/" + myCase.getId() + "/hearings")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void unassignedLawyerGets403AndOnlySeesOwnCalendarHearings() throws Exception {
        User junior1 = createUser("Junior Lawyer");
        User junior2 = createUser("Junior Lawyer");
        User senior = createUser("Senior Lawyer");

        LegalCase case1 = createAssignedCase(junior1);
        LegalCase case2 = createAssignedCase(junior2);

        Hearing h1 = hearingRepository.save(new Hearing(case1, LocalDate.of(2026, 12, 22), LocalTime.of(9, 0)));
        Hearing h2 = hearingRepository.save(new Hearing(case2, LocalDate.of(2026, 12, 23), LocalTime.of(10, 30)));

        String token1 = bearer(junior1, AppRole.JUNIOR_LAWYER);

        // Junior 1 cannot list or schedule hearings on Case 2
        mockMvc.perform(get("/api/v1/cases/" + case2.getId() + "/hearings")
                        .header("Authorization", token1))
                .andExpect(status().isForbidden());

        // Junior 1's calendar shows h1 (assignedToMe=true) and h2 (assignedToMe=false)
        mockMvc.perform(get("/api/v1/hearings").header("Authorization", token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + h1.getId() + ")].assignedToMe", hasItem(true)))
                .andExpect(jsonPath("$[?(@.id==" + h2.getId() + ")].assignedToMe", hasItem(false)));

        // Senior Lawyer sees both h1 and h2 (with assignedToMe=false since senior is not assigned)
        mockMvc.perform(get("/api/v1/hearings").header("Authorization", bearer(senior, AppRole.SENIOR_LAWYER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(h1.getId().intValue())))
                .andExpect(jsonPath("$[*].id", hasItem(h2.getId().intValue())))
                .andExpect(jsonPath("$[?(@.id==" + h1.getId() + ")].assignedToMe", hasItem(false)));

        // Junior 1 can update hearing summary on h1, but not h2
        String updateBody = """
                {
                  "hearingDate": "2026-12-22",
                  "hearingTime": "09:00:00",
                  "courtRoomNo": "Court 01",
                  "judge": "Hon. B. Perera",
                  "purpose": "Adjourned for trial"
                }
                """;
        mockMvc.perform(put("/api/v1/hearings/" + h1.getId())
                        .header("Authorization", token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purpose").value("Adjourned for trial"));

        mockMvc.perform(put("/api/v1/hearings/" + h2.getId())
                        .header("Authorization", token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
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
