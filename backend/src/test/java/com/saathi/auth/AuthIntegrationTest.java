package com.saathi.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.LoginRequest;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.service.AuthService;
import com.saathi.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("User Registration - Success Flow")
    void testUserRegistrationSuccess() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "newuser@saathi.org",
                "Password123!",
                "Jane",
                "Doe",
                "JaneD"
        );
        request.setInstitution("MIT");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("newuser@saathi.org"))
                .andExpect(jsonPath("$.data.firstName").value("Jane"))
                .andExpect(jsonPath("$.data.displayName").value("JaneD"));

        assertTrue(userRepository.existsByEmail("newuser@saathi.org"));
    }

    @Test
    @DisplayName("User Registration - Duplicate Email Rejection")
    void testUserRegistrationDuplicateEmail() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "duplicate@saathi.org",
                "Password123!",
                "John",
                "Smith",
                "JohnS"
        );

        // Register first time
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Register second time with duplicate email
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("User with this email already exists"));
    }

    @Test
    @DisplayName("User Login, Token Refresh, Get Me, and Logout Flow")
    void testFullAuthenticationCycle() throws Exception {
        // 1. Register User
        RegisterRequest registerReq = new RegisterRequest(
                "authcycle@saathi.org",
                "SecurePass123!",
                "Cycle",
                "User",
                "CycleUser"
        );
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        // 2. Login
        LoginRequest loginReq = new LoginRequest("authcycle@saathi.org", "SecurePass123!");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").exists())
                .andExpect(cookie().exists(AuthService.REFRESH_COOKIE_NAME))
                .andReturn();

        String responseBody = loginResult.getResponse().getContentAsString();
        String accessToken = objectMapper.readTree(responseBody).get("data").get("accessToken").asText();
        Cookie refreshCookie = loginResult.getResponse().getCookie(AuthService.REFRESH_COOKIE_NAME);
        assertNotNull(refreshCookie);

        // 3. Access Protected /api/auth/me
        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("authcycle@saathi.org"));

        // 4. Access /api/auth/me without token -> 401 Unauthorized
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // 5. Refresh Access Token using Refresh Cookie
        mockMvc.perform(post("/api/auth/refresh")
                .cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").exists());

        // 6. Logout
        mockMvc.perform(post("/api/auth/logout")
                .cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(cookie().maxAge(AuthService.REFRESH_COOKIE_NAME, 0));

        // 7. Refresh with Revoked Token should fail
        mockMvc.perform(post("/api/auth/refresh")
                .cookie(refreshCookie))
                .andExpect(status().isBadRequest());
    }
}
