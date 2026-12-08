package com.legal.diary_backend.cases;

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
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CaseIntegrationTests {

    private static final String CASES_URL = "/api/v1/cases";

    @Autowired private MockMvc mockMvc;
    @Autowired private ClientRepository clientRepository;
    @Autowired private LegalCaseRepository legalCaseRepository;
    @Autowired private CaseAssignmentRepository caseAssignmentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get(CASES_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createCaseAssignsLeadLawyerAndReturns201() throws Exception {
        User junior = createUser("Junior Lawyer");
        Client client = createClient("Nimal Perera");
        String caseNo = uniqueCaseNumber();

        String body = """
                {
                  "caseNumber": "%s",
                  "caseType": "Civil",
                  "courtName": "Colombo District Court",
                  "judge": "Hon. A. Silva",
                  "courtRoom": "Court 03",
                  "defendant": "ABC Holdings",
                  "status": "ongoing",
                  "lifecycleStatus": "Active",
                  "clientId": %d
                }
                """.formatted(caseNo, client.getId());

        mockMvc.perform(post(CASES_URL)
                        .header("Authorization", bearer(junior, AppRole.JUNIOR_LAWYER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caseNumber").value(caseNo))
                .andExpect(jsonPath("$.clientName").value("Nimal Perera"))
                .andExpect(jsonPath("$.assignments[0].userId").value(junior.getId()))
                .andExpect(jsonPath("$.assignments[0].assignmentType").value("lead"));
    }

    @Test
    void juniorLawyerOnlySeesFullDetailsForAppointedCasesAndGets403OnOthers() throws Exception {
        User junior1 = createUser("Junior Lawyer");
        User junior2 = createUser("Junior Lawyer");
        Client client = createClient("Dilani Fernando");

        LegalCase myCase = createAssignedCase(uniqueCaseNumber(), client, junior1);
        LegalCase otherCase = createAssignedCase(uniqueCaseNumber(), client, junior2);

        String token1 = bearer(junior1, AppRole.JUNIOR_LAWYER);

        // List endpoint: myCase has clientName & assignedToMe=true; otherCase hides clientName & assignedToMe=false
        mockMvc.perform(get(CASES_URL).header("Authorization", token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + myCase.getId() + ")].assignedToMe", hasItem(true)))
                .andExpect(jsonPath("$[?(@.id == " + myCase.getId() + ")].clientName", hasItem("Dilani Fernando")))
                .andExpect(jsonPath("$[?(@.id == " + otherCase.getId() + ")].assignedToMe", hasItem(false)))
                .andExpect(jsonPath("$[?(@.id == " + otherCase.getId() + ")].clientName", hasItem(nullValue())));

        // Detail endpoint: appointed case succeeds, unappointed case returns 403
        mockMvc.perform(get(CASES_URL + "/" + myCase.getId()).header("Authorization", token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseNumber").value(myCase.getCaseNumber()));

        mockMvc.perform(get(CASES_URL + "/" + otherCase.getId()).header("Authorization", token1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Update endpoint: unappointed case returns 403
        String updateBody = """
                {
                  "caseNumber": "%s",
                  "caseType": "Civil",
                  "courtName": "High Court",
                  "status": "ongoing",
                  "lifecycleStatus": "Active",
                  "clientId": %d
                }
                """.formatted(otherCase.getCaseNumber(), client.getId());

        mockMvc.perform(put(CASES_URL + "/" + otherCase.getId())
                        .header("Authorization", token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isForbidden());
    }

    @Test
    void seniorLawyerCanViewAnyCase() throws Exception {
        User junior = createUser("Junior Lawyer");
        User senior = createUser("Senior Lawyer");
        Client client = createClient("Kamal Jayawardena");
        LegalCase juniorCase = createAssignedCase(uniqueCaseNumber(), client, junior);

        String seniorToken = bearer(senior, AppRole.SENIOR_LAWYER);

        mockMvc.perform(get(CASES_URL + "/" + juniorCase.getId()).header("Authorization", seniorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseNumber").value(juniorCase.getCaseNumber()));
    }

    @Test
    void assigningSupportLawyerGrantsAccess() throws Exception {
        User lead = createUser("Junior Lawyer");
        User support = createUser("Junior Lawyer");
        Client client = createClient("Saman Silva");
        LegalCase legalCase = createAssignedCase(uniqueCaseNumber(), client, lead);

        String assignBody = """
                {
                  "userId": %d,
                  "assignmentType": "support"
                }
                """.formatted(support.getId());

        mockMvc.perform(post(CASES_URL + "/" + legalCase.getId() + "/assignments")
                        .header("Authorization", bearer(lead, AppRole.JUNIOR_LAWYER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignments.length()").value(2));

        mockMvc.perform(get(CASES_URL + "/" + legalCase.getId())
                        .header("Authorization", bearer(support, AppRole.JUNIOR_LAWYER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseNumber").value(legalCase.getCaseNumber()));
    }

    @Test
    void duplicateCaseNumberReturns409() throws Exception {
        User junior = createUser("Junior Lawyer");
        Client client = createClient("Anura Dias");
        String caseNo = uniqueCaseNumber();
        createAssignedCase(caseNo, client, junior);

        String body = """
                {
                  "caseNumber": "%s",
                  "caseType": "Criminal",
                  "courtName": "Magistrate Court",
                  "status": "ongoing",
                  "lifecycleStatus": "Filed",
                  "clientId": %d
                }
                """.formatted(caseNo, client.getId());

        mockMvc.perform(post(CASES_URL)
                        .header("Authorization", bearer(junior, AppRole.JUNIOR_LAWYER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    private LegalCase createAssignedCase(String caseNumber, Client client, User lawyer) {
        LegalCase legalCase = legalCaseRepository.save(
                new LegalCase(caseNumber, "Civil", "Colombo District Court", "ongoing", "Active", client));
        caseAssignmentRepository.save(new CaseAssignment(legalCase, lawyer, "lead"));
        return legalCase;
    }

    private Client createClient(String name) {
        return clientRepository.save(new Client(name, "NIC-" + UUID.randomUUID().toString().substring(0, 8)));
    }

    private User createUser(String roleName) {
        Role role = roleRepository.save(new Role(roleName));
        String email = "user-" + UUID.randomUUID().toString().substring(0, 8) + "@lexis.test";
        return userRepository.save(new User("Test " + roleName, email, "hashed-password", role));
    }

    private String bearer(User user, AppRole role) {
        return "Bearer " + jwtService.createToken(user.getId(), role).token();
    }

    private String uniqueCaseNumber() {
        return "LC-2026-" + UUID.randomUUID().toString().substring(0, 6);
    }
}
