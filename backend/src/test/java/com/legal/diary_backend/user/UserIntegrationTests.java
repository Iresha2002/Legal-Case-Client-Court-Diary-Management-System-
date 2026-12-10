package com.legal.diary_backend.user;

import com.legal.diary_backend.entity.Role;
import com.legal.diary_backend.entity.User;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserIntegrationTests {

    private static final String USERS_URL = "/api/v1/users";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get(USERS_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void seniorLawyerCanCreateUserAndNewUserCanLogIn() throws Exception {
        String email = uniqueEmail();
        String body = """
                {
                  "name": "Hasini Thennakoon",
                  "email": "%s",
                  "password": "StrongPassword1!",
                  "role": "Junior Lawyer"
                }
                """.formatted(email);

        mockMvc.perform(post(USERS_URL)
                        .header("Authorization", tokenFor(AppRole.SENIOR_LAWYER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Hasini Thennakoon"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("Junior Lawyer"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(get(USERS_URL)
                        .header("Authorization", tokenFor(AppRole.JUNIOR_LAWYER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem(email)));

        String loginBody = """
                {
                  "email": "%s",
                  "password": "StrongPassword1!"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_JUNIOR_LAWYER"));
    }

    @Test
    void juniorLawyerCannotCreateUserReturns403() throws Exception {
        String body = """
                {
                  "name": "Unauthorized User",
                  "email": "%s",
                  "password": "StrongPassword1!",
                  "role": "Junior Lawyer"
                }
                """.formatted(uniqueEmail());

        mockMvc.perform(post(USERS_URL)
                        .header("Authorization", tokenFor(AppRole.JUNIOR_LAWYER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        String email = uniqueEmail();
        Role role = roleRepository.findByName("Junior Lawyer")
                .orElseGet(() -> roleRepository.save(new Role("Junior Lawyer")));
        userRepository.save(new User("Existing Lawyer", email, "hashed-password", role));

        String body = """
                {
                  "name": "Duplicate Lawyer",
                  "email": "%s",
                  "password": "StrongPassword1!",
                  "role": "Junior Lawyer"
                }
                """.formatted(email);

        mockMvc.perform(post(USERS_URL)
                        .header("Authorization", tokenFor(AppRole.SENIOR_LAWYER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    private String tokenFor(AppRole role) {
        return "Bearer " + jwtService.createToken(1L, role).token();
    }

    private String uniqueEmail() {
        return "lawyer-" + UUID.randomUUID().toString().substring(0, 8) + "@lexis.test";
    }
}
