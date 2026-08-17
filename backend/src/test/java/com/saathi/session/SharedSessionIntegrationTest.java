package com.saathi.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.ParticipantStatus;
import com.saathi.common.enums.SharedSessionState;
import com.saathi.common.enums.SubjectCategory;
import com.saathi.partner.dto.SendPartnerRequest;
import com.saathi.partner.service.PartnerService;
import com.saathi.session.entity.SharedSessionParticipant;
import com.saathi.session.entity.SharedStudySession;
import com.saathi.session.repository.SharedSessionParticipantRepository;
import com.saathi.session.repository.SharedStudySessionRepository;
import com.saathi.session.service.SharedSessionService;
import com.saathi.session.shared.dto.SharedStudySessionDto;
import com.saathi.session.shared.dto.StudyInvitationRequest;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SharedSessionIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private PartnerService partnerService;
    @Autowired private SubjectService subjectService;
    @Autowired private SharedSessionService sharedSessionService;
    @Autowired private SharedStudySessionRepository sharedStudySessionRepository;
    @Autowired private SharedSessionParticipantRepository participantRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private ObjectMapper objectMapper;

    private User host;
    private User partner;
    private User nonPartner;
    private String tokenHost;
    private String tokenPartner;
    private String tokenNonPartner;
    private SubjectDto hostSubject;

    @BeforeEach
    void setUp() {
        UserDto dtoHost = authService.register(new RegisterRequest("host_sh@saathi.org", "Pass123!", "Sagar", "Host", "SagarH"));
        UserDto dtoPartner = authService.register(new RegisterRequest("partner_sh@saathi.org", "Pass123!", "Nidhi", "Partner", "NidhiP"));
        UserDto dtoNonPartner = authService.register(new RegisterRequest("nonpartner_sh@saathi.org", "Pass123!", "Charlie", "Other", "CharlieO"));

        host = userRepository.findById(dtoHost.getId()).orElseThrow();
        partner = userRepository.findById(dtoPartner.getId()).orElseThrow();
        nonPartner = userRepository.findById(dtoNonPartner.getId()).orElseThrow();

        tokenHost = jwtTokenProvider.generateAccessToken(host);
        tokenPartner = jwtTokenProvider.generateAccessToken(partner);
        tokenNonPartner = jwtTokenProvider.generateAccessToken(nonPartner);

        hostSubject = subjectService.createSubject(host, new SubjectCreateRequest("Data Structures", "CS201", "#4F46E5", SubjectCategory.ACADEMIC));
        subjectService.createSubject(partner, new SubjectCreateRequest("Algorithms", "CS301", "#10B981", SubjectCategory.ACADEMIC));

        // Connect host and partner
        var req = partnerService.sendRequest(host, new SendPartnerRequest(partner.getId()));
        partnerService.acceptRequest(partner, req.getId());
    }

    @Test
    @DisplayName("Host sends study invitation to partner (201 Created)")
    void testSendStudyInvitation() throws Exception {
        StudyInvitationRequest inviteReq = new StudyInvitationRequest(
                partner.getId(), hostSubject.getId(), 2700, "Complete Trees and Graphs chapter");
        String body = objectMapper.writeValueAsString(inviteReq);

        mockMvc.perform(post("/api/shared-sessions/invite")
                        .header("Authorization", "Bearer " + tokenHost)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.hostDisplayName").value("SagarH"))
                .andExpect(jsonPath("$.data.sessionState").value("WAITING"))
                .andExpect(jsonPath("$.data.plannedDurationSeconds").value(2700))
                .andExpect(jsonPath("$.data.objective").value("Complete Trees and Graphs chapter"));
    }

    @Test
    @DisplayName("Reject inviting a non-partner (403 Forbidden)")
    void testRejectNonPartnerInvitation() throws Exception {
        StudyInvitationRequest inviteReq = new StudyInvitationRequest(
                nonPartner.getId(), hostSubject.getId(), 1500, "Unauthorized invite");
        String body = objectMapper.writeValueAsString(inviteReq);

        mockMvc.perform(post("/api/shared-sessions/invite")
                        .header("Authorization", "Bearer " + tokenHost)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Partner accepts invitation -> session becomes ACTIVE and individual sessions created")
    void testAcceptInvitationAndStartSession() throws Exception {
        SharedStudySessionDto created = sharedSessionService.invitePartner(
                host, new StudyInvitationRequest(partner.getId(), hostSubject.getId(), 3000, "Shared DB study"));

        // Partner accepts
        mockMvc.perform(post("/api/shared-sessions/" + created.getId() + "/accept")
                        .header("Authorization", "Bearer " + tokenPartner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionState").value("ACTIVE"))
                .andExpect(jsonPath("$.data.actualStartTime").isNotEmpty());

        // Verify database participants
        var participants = participantRepository.findBySharedStudySessionId(created.getId());
        assertEquals(2, participants.size());
        assertTrue(participants.stream().allMatch(p -> p.getStatus() == ParticipantStatus.JOINED));
        assertTrue(participants.stream().allMatch(p -> p.getIndividualSession() != null));
    }

    @Test
    @DisplayName("Partner declines invitation -> session becomes CANCELLED")
    void testDeclineInvitation() throws Exception {
        SharedStudySessionDto created = sharedSessionService.invitePartner(
                host, new StudyInvitationRequest(partner.getId(), hostSubject.getId(), 1500, "Quick study"));

        mockMvc.perform(post("/api/shared-sessions/" + created.getId() + "/decline")
                        .header("Authorization", "Bearer " + tokenPartner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionState").value("CANCELLED"));
    }

    @Test
    @DisplayName("Host controls: Pause, Resume, and Finish synchronized session")
    void testHostControlsLifecycle() throws Exception {
        SharedStudySessionDto created = sharedSessionService.invitePartner(
                host, new StudyInvitationRequest(partner.getId(), hostSubject.getId(), 1800, "Sync test"));
        sharedSessionService.acceptInvitation(partner, created.getId());

        // 1. Host pauses session
        mockMvc.perform(post("/api/shared-sessions/" + created.getId() + "/pause")
                        .header("Authorization", "Bearer " + tokenHost))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionState").value("PAUSED"));

        // 2. Host resumes session
        mockMvc.perform(post("/api/shared-sessions/" + created.getId() + "/resume")
                        .header("Authorization", "Bearer " + tokenHost))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionState").value("ACTIVE"));

        // 3. Host finishes session
        mockMvc.perform(post("/api/shared-sessions/" + created.getId() + "/finish")
                        .header("Authorization", "Bearer " + tokenHost))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionState").value("COMPLETED"));

        SharedStudySession finished = sharedStudySessionRepository.findById(created.getId()).orElseThrow();
        assertEquals(SharedSessionState.COMPLETED, finished.getSessionState());
    }

    @Test
    @DisplayName("Participant leaves session early -> records individual participation duration")
    void testParticipantLeavesEarly() throws Exception {
        SharedStudySessionDto created = sharedSessionService.invitePartner(
                host, new StudyInvitationRequest(partner.getId(), hostSubject.getId(), 3600, "Long study"));
        sharedSessionService.acceptInvitation(partner, created.getId());

        // Partner leaves
        mockMvc.perform(post("/api/shared-sessions/" + created.getId() + "/leave")
                        .header("Authorization", "Bearer " + tokenPartner))
                .andExpect(status().isOk());

        SharedSessionParticipant partnerPart = participantRepository.findBySharedStudySessionIdAndUserId(created.getId(), partner.getId()).orElseThrow();
        assertEquals(ParticipantStatus.LEFT, partnerPart.getStatus());
        assertNotNull(partnerPart.getLeftAt());

        // Host finishes later
        sharedSessionService.finishSession(host, created.getId());
        SharedSessionParticipant hostPart = participantRepository.findBySharedStudySessionIdAndUserId(created.getId(), host.getId()).orElseThrow();
        assertEquals(ParticipantStatus.JOINED, hostPart.getStatus());
    }
}
