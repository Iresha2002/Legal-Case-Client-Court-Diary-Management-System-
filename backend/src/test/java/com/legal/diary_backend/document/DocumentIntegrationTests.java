package com.legal.diary_backend.document;

import com.legal.diary_backend.entity.CaseAssignment;
import com.legal.diary_backend.entity.Client;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.Role;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.repository.CaseAssignmentRepository;
import com.legal.diary_backend.repository.ClientRepository;
import com.legal.diary_backend.repository.DocumentRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.repository.RoleRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AppRole;
import com.legal.diary_backend.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.documents.storage-dir=${java.io.tmpdir}/lexis-doc-tests")
class DocumentIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ClientRepository clientRepository;
    @Autowired private LegalCaseRepository legalCaseRepository;
    @Autowired private CaseAssignmentRepository caseAssignmentRepository;
    @Autowired private DocumentRepository documentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/cases/1/documents"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void assignedLawyerCanUploadListDownloadAndDeleteDocument() throws Exception {
        User junior = createUser("Junior Lawyer");
        LegalCase myCase = createAssignedCase(junior);
        String token = bearer(junior, AppRole.JUNIOR_LAWYER);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "witness-statement.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "PDF-CONTENT".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/cases/" + myCase.getId() + "/documents")
                        .file(file)
                        .param("documentType", "Affidavit")
                        .param("fileName", "Signed Witness Statement")
                        .header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caseId").value(myCase.getId()))
                .andExpect(jsonPath("$.fileName").value("Signed Witness Statement.pdf"))
                .andExpect(jsonPath("$.documentTypeName").value("Affidavit"))
                .andExpect(jsonPath("$.uploadedById").value(junior.getId()));

        mockMvc.perform(get("/api/v1/cases/" + myCase.getId() + "/documents")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        Long docId = documentRepository.findByLegalCase_IdOrderByUploadedAtDescIdDesc(myCase.getId()).get(0).getId();

        mockMvc.perform(get("/api/v1/documents/" + docId + "/download?download=true")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"Signed Witness Statement.pdf\""))
                .andExpect(content().bytes("PDF-CONTENT".getBytes(StandardCharsets.UTF_8)));

        mockMvc.perform(delete("/api/v1/documents/" + docId)
                        .header("Authorization", token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/cases/" + myCase.getId() + "/documents")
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
        String token1 = bearer(junior1, AppRole.JUNIOR_LAWYER);
        String token2 = bearer(junior2, AppRole.JUNIOR_LAWYER);
        String seniorToken = bearer(senior, AppRole.SENIOR_LAWYER);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "deed.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "DEED-DATA".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/cases/" + case2.getId() + "/documents")
                        .file(file)
                        .param("documentType", "Evidence")
                        .header("Authorization", token2))
                .andExpect(status().isCreated());

        Long docId = documentRepository.findByLegalCase_IdOrderByUploadedAtDescIdDesc(case2.getId()).get(0).getId();

        mockMvc.perform(get("/api/v1/cases/" + case2.getId() + "/documents")
                        .header("Authorization", token1))
                .andExpect(status().isForbidden());

        mockMvc.perform(multipart("/api/v1/cases/" + case2.getId() + "/documents")
                        .file(file)
                        .param("documentType", "Evidence")
                        .header("Authorization", token1))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/documents/" + docId + "/download")
                        .header("Authorization", token1))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/documents/" + docId)
                        .header("Authorization", token1))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/cases/" + case2.getId() + "/documents")
                        .header("Authorization", seniorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(delete("/api/v1/documents/" + docId)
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
