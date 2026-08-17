package com.saathi.presence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.ScheduleVisibility;
import com.saathi.common.enums.SessionType;
import com.saathi.common.enums.SubjectCategory;
import com.saathi.partner.dto.SendPartnerRequest;
import com.saathi.partner.service.PartnerService;
import com.saathi.presence.dto.UserPresenceDto;
import com.saathi.presence.model.PresenceStatus;
import com.saathi.presence.service.PresenceService;
import com.saathi.session.dto.StartSessionRequest;
import com.saathi.session.dto.StudySessionResponse;
import com.saathi.session.service.StudySessionService;
import com.saathi.subject.dto.SubjectCreateRequest;
import com.saathi.subject.dto.SubjectDto;
import com.saathi.subject.service.SubjectService;
import com.saathi.user.dto.UserDto;
import com.saathi.user.dto.UserPrivacySettingsUpdateRequest;
import com.saathi.user.entity.User;
import com.saathi.user.repository.UserRepository;
import com.saathi.user.service.UserPrivacyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RealTimePresenceIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private PartnerService partnerService;
    @Autowired private PresenceService presenceService;
    @Autowired private StudySessionService studySessionService;
    @Autowired private SubjectService subjectService;
    @Autowired private UserPrivacyService userPrivacyService;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;
    private SubjectDto subjectA;

    @BeforeEach
    void setUp() {
        UserDto dtoA = authService.register(new RegisterRequest("pres_a@saathi.org", "Pass123!", "Alice", "Pres", "AliceP"));
        UserDto dtoB = authService.register(new RegisterRequest("pres_b@saathi.org", "Pass123!", "Bob", "Pres", "BobP"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);

        subjectA = subjectService.createSubject(userA, new SubjectCreateRequest("Discrete Math", "MATH201", "#4F46E5", SubjectCategory.ACADEMIC));

        // Connect Alice and Bob
        var req = partnerService.sendRequest(userA, new SendPartnerRequest(userB.getId()));
        partnerService.acceptRequest(userB, req.getId());
    }

    @Test
    @DisplayName("Heartbeat refreshes user presence and marks online")
    void testHeartbeat() throws Exception {
        mockMvc.perform(post("/api/presence/heartbeat")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        UserPresenceDto presence = presenceService.getPresenceForViewer(userA.getId(), userB);
        assertEquals(PresenceStatus.ONLINE, presence.getStatus());
    }

    @Test
    @DisplayName("Focus session lifecycle transitions presence (STUDYING -> PAUSED -> STUDYING -> ONLINE)")
    void testFocusSessionPresenceTransitions() {
        presenceService.setUserOnline(userA);
        UserPresenceDto initial = presenceService.getPresenceForViewer(userA.getId(), userB);
        assertEquals(PresenceStatus.ONLINE, initial.getStatus());

        // 1. Start study session
        StudySessionResponse session = studySessionService.startSession(userA, new StartSessionRequest(
                subjectA.getId(), SessionType.POMODORO, 1500, "Math theorem proofs"));

        UserPresenceDto studying = presenceService.getPresenceForViewer(userA.getId(), userB);
        assertEquals(PresenceStatus.STUDYING, studying.getStatus());
        assertEquals("Discrete Math", studying.getCurrentSubjectName());

        // 2. Pause session
        studySessionService.pauseSession(userA, session.getId());
        UserPresenceDto paused = presenceService.getPresenceForViewer(userA.getId(), userB);
        assertEquals(PresenceStatus.PAUSED, paused.getStatus());

        // 3. Resume session
        studySessionService.resumeSession(userA, session.getId());
        UserPresenceDto resumed = presenceService.getPresenceForViewer(userA.getId(), userB);
        assertEquals(PresenceStatus.STUDYING, resumed.getStatus());

        // 4. Complete session
        studySessionService.completeSession(userA, session.getId());
        UserPresenceDto completed = presenceService.getPresenceForViewer(userA.getId(), userB);
        assertEquals(PresenceStatus.ONLINE, completed.getStatus());
    }

    @Test
    @DisplayName("Privacy restriction masks study status to ONLINE and hides subject")
    void testPrivacySessionVisibilityMasking() {
        // Alice starts a study session
        studySessionService.startSession(userA, new StartSessionRequest(
                subjectA.getId(), SessionType.POMODORO, 1500, "Math proofs"));

        // Alice sets sessionVisibility to PRIVATE
        UserPrivacySettingsUpdateRequest privacyUpdate = new UserPrivacySettingsUpdateRequest();
        privacyUpdate.setSessionVisibility(ScheduleVisibility.PRIVATE);
        userPrivacyService.updatePrivacySettings(userA, privacyUpdate);

        // Bob views Alice's presence -> status is masked to ONLINE, subject is null
        UserPresenceDto masked = presenceService.getPresenceForViewer(userA.getId(), userB);
        assertEquals(PresenceStatus.ONLINE, masked.getStatus());
        assertNull(masked.getCurrentSubjectName());

        // Alice viewing her own presence sees actual status
        UserPresenceDto self = presenceService.getPresenceForViewer(userA.getId(), userA);
        assertEquals(PresenceStatus.STUDYING, self.getStatus());
        assertEquals("Discrete Math", self.getCurrentSubjectName());
    }

    @Test
    @DisplayName("Query partners presence list via REST endpoint")
    void testGetPartnersPresence() throws Exception {
        presenceService.setUserOnline(userA);

        mockMvc.perform(get("/api/presence/partners")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].displayName").value("AliceP"))
                .andExpect(jsonPath("$.data[0].status").value("ONLINE"));
    }
}
