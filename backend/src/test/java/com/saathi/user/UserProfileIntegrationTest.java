package com.saathi.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.ScheduleVisibility;
import com.saathi.user.dto.UserDto;
import com.saathi.user.dto.UserProfileUpdateRequest;
import com.saathi.user.dto.UserPrivacySettingsUpdateRequest;
import com.saathi.user.entity.User;
import com.saathi.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    private User testUser;
    private String token;

    @BeforeEach
    void setUp() {
        RegisterRequest registerReq = new RegisterRequest(
                "profileuser@saathi.org",
                "Password123!",
                "Alex",
                "Rivera",
                "AlexR"
        );
        UserDto registered = authService.register(registerReq);
        testUser = userRepository.findById(registered.getId()).orElseThrow();
        token = jwtTokenProvider.generateAccessToken(testUser);
    }

    @Test
    @DisplayName("Get Authenticated User Profile")
    void testGetProfileSuccess() throws Exception {
        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("profileuser@saathi.org"))
                .andExpect(jsonPath("$.data.firstName").value("Alex"))
                .andExpect(jsonPath("$.data.privacySettings.scheduleVisibility").value("PARTNERS_ONLY"));
    }

    @Test
    @DisplayName("Update Profile Editable Fields")
    void testUpdateProfileSuccess() throws Exception {
        UserProfileUpdateRequest updateReq = new UserProfileUpdateRequest(
                "Alexander",
                "Rivera-Smith",
                "AlexRS",
                "Stanford University",
                "America/Los_Angeles"
        );

        mockMvc.perform(patch("/api/users/me")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.firstName").value("Alexander"))
                .andExpect(jsonPath("$.data.lastName").value("Rivera-Smith"))
                .andExpect(jsonPath("$.data.displayName").value("AlexRS"))
                .andExpect(jsonPath("$.data.institution").value("Stanford University"))
                .andExpect(jsonPath("$.data.timezone").value("America/Los_Angeles"));
    }

    @Test
    @DisplayName("Read and Update Privacy Settings")
    void testPrivacySettingsUpdateSuccess() throws Exception {
        UserPrivacySettingsUpdateRequest privacyReq = new UserPrivacySettingsUpdateRequest(
                ScheduleVisibility.PUBLIC,
                ScheduleVisibility.PRIVATE,
                ScheduleVisibility.PARTNERS_ONLY
        );

        mockMvc.perform(patch("/api/users/me/privacy")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(privacyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.scheduleVisibility").value("PUBLIC"))
                .andExpect(jsonPath("$.data.sessionVisibility").value("PRIVATE"))
                .andExpect(jsonPath("$.data.statsVisibility").value("PARTNERS_ONLY"));
    }

    @Test
    @DisplayName("Unauthenticated Access Rejection")
    void testUnauthenticatedProfileAccess() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }
}
