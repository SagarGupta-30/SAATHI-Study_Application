package com.saathi.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.SessionStatus;
import com.saathi.common.enums.SessionType;
import com.saathi.common.enums.SubjectCategory;
import com.saathi.session.dto.StartSessionRequest;
import com.saathi.subject.dto.SubjectCreateRequest;
import com.saathi.subject.dto.SubjectDto;
import com.saathi.subject.service.SubjectService;
import com.saathi.user.dto.UserDto;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudySessionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SubjectService subjectService;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;

    private SubjectDto subjectA;
    private SubjectDto subjectB;

    @BeforeEach
    void setUp() {
        UserDto dtoA = authService.register(new RegisterRequest("sessionusera@saathi.org", "Pass123!", "Sess", "A", "SessA"));
        UserDto dtoB = authService.register(new RegisterRequest("sessionuserb@saathi.org", "Pass123!", "Sess", "B", "SessB"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);

        subjectA = subjectService.createSubject(userA, new SubjectCreateRequest("Algorithms", "CS301", "#4F46E5", SubjectCategory.ACADEMIC));
        subjectB = subjectService.createSubject(userB, new SubjectCreateRequest("Physics", "PHYS101", "#10B981", SubjectCategory.ACADEMIC));
    }

    @Test
    @DisplayName("Start Session and Active Recovery")
    void testStartAndActiveRecovery() throws Exception {
        StartSessionRequest startReq = new StartSessionRequest(
                subjectA.getId(),
                SessionType.POMODORO,
                1500,
                "Study binary search trees"
        );

        MvcResult result = mockMvc.perform(post("/api/study/sessions")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("RUNNING"))
                .andExpect(jsonPath("$.data.objective").value("Study binary search trees"))
                .andReturn();

        String sessionIdStr = objectMapper.readTree(result.getResponse().getContentAsString()).get("data").get("id").asText();

        // Query active session endpoint
        mockMvc.perform(get("/api/study/sessions/active")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(sessionIdStr))
                .andExpect(jsonPath("$.data.status").value("RUNNING"));
    }

    @Test
    @DisplayName("Active Session Conflict Guard - Reject Second Active Session with 409 Conflict")
    void testActiveSessionConflictGuard() throws Exception {
        StartSessionRequest firstReq = new StartSessionRequest(subjectA.getId(), SessionType.POMODORO, 1500, "First session");
        mockMvc.perform(post("/api/study/sessions")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(firstReq)))
                .andExpect(status().isCreated());

        // Attempting to start second session while first is RUNNING -> 409 CONFLICT
        StartSessionRequest secondReq = new StartSessionRequest(subjectA.getId(), SessionType.CUSTOM, 1800, "Second session");
        mockMvc.perform(post("/api/study/sessions")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(secondReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("You already have an active study session. Complete or cancel it before starting a new one."));
    }

    @Test
    @DisplayName("Session Pause, Resume, and Complete Lifecycle")
    void testPauseResumeCompleteLifecycle() throws Exception {
        // 1. Start Session
        StartSessionRequest startReq = new StartSessionRequest(subjectA.getId(), SessionType.DEEP_FOCUS, 3600, "Deep Work");
        MvcResult startRes = mockMvc.perform(post("/api/study/sessions")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn();

        String sessionIdStr = objectMapper.readTree(startRes.getResponse().getContentAsString()).get("data").get("id").asText();

        // 2. Pause Session
        mockMvc.perform(post("/api/study/sessions/" + sessionIdStr + "/pause")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAUSED"));

        // 3. Resume Session
        mockMvc.perform(post("/api/study/sessions/" + sessionIdStr + "/resume")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RUNNING"));

        // 4. Complete Session
        mockMvc.perform(post("/api/study/sessions/" + sessionIdStr + "/complete")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.completedAt").exists());

        // 5. Attempting to Resume Completed Session -> Rejection
        mockMvc.perform(post("/api/study/sessions/" + sessionIdStr + "/resume")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Subject Ownership Security Check")
    void testSubjectOwnershipGuard() throws Exception {
        // User A tries to start session with User B's subject -> Rejection
        StartSessionRequest invalidReq = new StartSessionRequest(subjectB.getId(), SessionType.POMODORO, 1500, "Hacked Session");
        mockMvc.perform(post("/api/study/sessions")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Subject not found or access denied"));
    }
}
