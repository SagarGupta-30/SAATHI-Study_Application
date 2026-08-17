package com.saathi.partner;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.ActivityType;
import com.saathi.common.enums.ScheduleVisibility;
import com.saathi.common.enums.SessionType;
import com.saathi.common.enums.SubjectCategory;
import com.saathi.schedule.dto.DailyScheduleRequest;
import com.saathi.schedule.service.ScheduleService;
import com.saathi.session.dto.StartSessionRequest;
import com.saathi.session.service.StudySessionService;
import com.saathi.subject.dto.SubjectCreateRequest;
import com.saathi.subject.dto.SubjectDto;
import com.saathi.subject.service.SubjectService;
import com.saathi.user.dto.UserDto;
import com.saathi.user.dto.UserPrivacySettingsUpdateRequest;
import com.saathi.user.entity.User;
import com.saathi.user.repository.UserRepository;
import com.saathi.user.service.UserService;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PartnerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private UserService userService;
    @Autowired private com.saathi.user.service.UserPrivacyService userPrivacyService;
    @Autowired private SubjectService subjectService;
    @Autowired private ScheduleService scheduleService;
    @Autowired private StudySessionService studySessionService;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private User userC;
    private String tokenA;
    private String tokenB;
    private String tokenC;
    private SubjectDto subjectB;

    @BeforeEach
    void setUp() {
        UserDto dtoA = authService.register(new RegisterRequest("partner_a@saathi.org", "Pass123!", "Alice", "Smith", "AliceS"));
        UserDto dtoB = authService.register(new RegisterRequest("partner_b@saathi.org", "Pass123!", "Bob", "Jones", "BobJ"));
        UserDto dtoC = authService.register(new RegisterRequest("partner_c@saathi.org", "Pass123!", "Charlie", "Brown", "CharlieB"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();
        userC = userRepository.findById(dtoC.getId()).orElseThrow();

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);
        tokenC = jwtTokenProvider.generateAccessToken(userC);

        subjectB = subjectService.createSubject(userB, new SubjectCreateRequest("Algorithms", "CS301", "#4F46E5", SubjectCategory.ACADEMIC));
    }

    // =========================================================================
    // 1. USER SEARCH
    // =========================================================================

    @Test
    @DisplayName("User search excludes self and returns safe public fields")
    void testSearchUsers() throws Exception {
        mockMvc.perform(get("/api/partners/search?q=Bob")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].displayName").value("BobJ"))
                .andExpect(jsonPath("$.data.content[0].relationshipStatus").value("NONE"))
                .andExpect(jsonPath("$.data.content[0].password").doesNotExist());

        // Searching for Alice (self) as Alice should return empty
        mockMvc.perform(get("/api/partners/search?q=Alice")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty());
    }

    // =========================================================================
    // 2. PARTNER REQUESTS
    // =========================================================================

    @Test
    @DisplayName("Send valid partner request")
    void testSendPartnerRequest() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userB.getId().toString()));

        mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.senderDisplayName").value("AliceS"))
                .andExpect(jsonPath("$.data.receiverDisplayName").value("BobJ"))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    @DisplayName("Reject sending partner request to self (400 Bad Request)")
    void testRejectSendRequestToSelf() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userA.getId().toString()));

        mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("You cannot send a study partner request to yourself"));
    }

    @Test
    @DisplayName("Reject duplicate pending partner request (409 Conflict)")
    void testRejectDuplicatePendingRequest() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userB.getId().toString()));

        // First request
        mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        // Duplicate request from A -> B
        mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A pending study partner request already exists with this user"));

        // Reverse duplicate request from B -> A
        String reverseBody = objectMapper.writeValueAsString(Map.of("userId", userA.getId().toString()));
        mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reverseBody))
                .andExpect(status().isConflict());
    }

    // =========================================================================
    // 3. INCOMING / OUTGOING REQUESTS
    // =========================================================================

    @Test
    @DisplayName("Query incoming and outgoing partner requests")
    void testIncomingAndOutgoingRequests() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userB.getId().toString()));
        mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        // Alice sees outgoing request
        mockMvc.perform(get("/api/partners/requests/outgoing")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].receiverDisplayName").value("BobJ"));

        // Bob sees incoming request
        mockMvc.perform(get("/api/partners/requests/incoming")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].senderDisplayName").value("AliceS"));
    }

    // =========================================================================
    // 4. ACCEPT / REJECT / CANCEL
    // =========================================================================

    @Test
    @DisplayName("Receiver accepts request and creates bidirectional connection")
    void testAcceptPartnerRequest() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userB.getId().toString()));
        MvcResult reqRes = mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String reqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("data").get("id").asText();

        // Bob accepts Alice's request
        mockMvc.perform(post("/api/partners/requests/" + reqId + "/accept")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("AliceS"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        // Alice sees Bob in partners list
        mockMvc.perform(get("/api/partners")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].displayName").value("BobJ"));

        // Bob sees Alice in partners list
        mockMvc.perform(get("/api/partners")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].displayName").value("AliceS"));
    }

    @Test
    @DisplayName("Sender cannot accept own request (400 Bad Request)")
    void testSenderCannotAcceptOwnRequest() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userB.getId().toString()));
        MvcResult reqRes = mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String reqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("data").get("id").asText();

        mockMvc.perform(post("/api/partners/requests/" + reqId + "/accept")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("You are not authorized to accept this request"));
    }

    @Test
    @DisplayName("Receiver rejects request")
    void testRejectPartnerRequest() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userB.getId().toString()));
        MvcResult reqRes = mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String reqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("data").get("id").asText();

        mockMvc.perform(post("/api/partners/requests/" + reqId + "/reject")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"));

        // No active partners
        mockMvc.perform(get("/api/partners")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    @DisplayName("Sender cancels pending request")
    void testCancelPartnerRequest() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userB.getId().toString()));
        MvcResult reqRes = mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String reqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("data").get("id").asText();

        mockMvc.perform(post("/api/partners/requests/" + reqId + "/cancel")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    // =========================================================================
    // 5. PARTNER REMOVAL
    // =========================================================================

    @Test
    @DisplayName("Remove study partner connection")
    void testRemovePartner() throws Exception {
        establishPartnershipAB();

        // Alice removes Bob
        mockMvc.perform(delete("/api/partners/" + userB.getId())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Neither user sees the other as an active partner
        mockMvc.perform(get("/api/partners")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());

        mockMvc.perform(get("/api/partners")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    // =========================================================================
    // 6. PRIVACY CONTROLS & SCHEDULE/STATS ACCESS
    // =========================================================================

    @Test
    @DisplayName("Partner can view schedule when scheduleVisibility is PARTNERS_ONLY")
    void testPartnerViewScheduleAllowed() throws Exception {
        establishPartnershipAB();

        // Bob creates a schedule entry
        LocalDate today = LocalDate.now();
        scheduleService.createDailySchedule(userB, new DailyScheduleRequest(
                today,
                LocalTime.of(10, 0),
                LocalTime.of(11, 0),
                "Bob's Algorithm Study",
                ActivityType.STUDY,
                subjectB.getId(),
                null,
                "Study note"
        ));

        // Alice views Bob's schedule
        mockMvc.perform(get("/api/partners/" + userB.getId() + "/schedule?date=" + today)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("Bob's Algorithm Study"));
    }

    @Test
    @DisplayName("Partner schedule view blocked when scheduleVisibility is PRIVATE (403 Forbidden)")
    void testPartnerViewSchedulePrivateBlocked() throws Exception {
        establishPartnershipAB();

        // Bob sets scheduleVisibility to PRIVATE
        UserPrivacySettingsUpdateRequest privacyUpdate = new UserPrivacySettingsUpdateRequest();
        privacyUpdate.setScheduleVisibility(ScheduleVisibility.PRIVATE);
        userPrivacyService.updatePrivacySettings(userB, privacyUpdate);

        // Alice attempts to view Bob's schedule -> 403 Forbidden
        mockMvc.perform(get("/api/partners/" + userB.getId() + "/schedule")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Unconnected user cannot access schedule or stats (403 Forbidden)")
    void testUnconnectedUserAccessBlocked() throws Exception {
        // Charlie is NOT connected to Bob
        mockMvc.perform(get("/api/partners/" + userB.getId() + "/schedule")
                        .header("Authorization", "Bearer " + tokenC))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/partners/" + userB.getId() + "/stats/today")
                        .header("Authorization", "Bearer " + tokenC))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Partner study status returns STUDYING when session running, or OFFLINE")
    void testPartnerStudyStatus() throws Exception {
        establishPartnershipAB();

        // Before Bob starts a session -> OFFLINE
        mockMvc.perform(get("/api/partners/" + userB.getId() + "/study-status")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OFFLINE"));

        // Bob starts a focus session
        studySessionService.startSession(userB, new StartSessionRequest(subjectB.getId(), SessionType.POMODORO, 1500, "Deep study"));

        // Alice sees Bob's status as STUDYING
        mockMvc.perform(get("/api/partners/" + userB.getId() + "/study-status")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("STUDYING"))
                .andExpect(jsonPath("$.data.currentSubjectName").value("Algorithms"));
    }

    // Helper: Establish active connection between Alice (A) and Bob (B)
    private void establishPartnershipAB() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userB.getId().toString()));
        MvcResult reqRes = mockMvc.perform(post("/api/partners/requests")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String reqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("data").get("id").asText();

        mockMvc.perform(post("/api/partners/requests/" + reqId + "/accept")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk());
    }
}
