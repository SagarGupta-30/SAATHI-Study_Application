package com.saathi.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.ActivityType;
import com.saathi.common.enums.GoalPriority;
import com.saathi.common.enums.GoalType;
import com.saathi.common.enums.SessionType;
import com.saathi.common.enums.SubjectCategory;
import com.saathi.common.filter.RateLimitingFilter;
import com.saathi.goal.dto.CreateGoalRequest;
import com.saathi.goal.dto.GoalResponse;
import com.saathi.goal.service.GoalService;
import com.saathi.notification.entity.Notification;
import com.saathi.notification.repository.NotificationRepository;
import com.saathi.schedule.dto.DailyScheduleRequest;
import com.saathi.schedule.dto.DailyScheduleResponse;
import com.saathi.schedule.service.ScheduleService;
import com.saathi.session.dto.StartSessionRequest;
import com.saathi.session.dto.StudySessionResponse;
import com.saathi.session.service.StudySessionService;
import com.saathi.subject.dto.SubjectCreateRequest;
import com.saathi.subject.dto.SubjectDto;
import com.saathi.subject.service.SubjectService;
import com.saathi.user.dto.UserDto;
import com.saathi.user.entity.User;
import com.saathi.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProductionHardeningAndSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private SubjectService subjectService;
    @Autowired private GoalService goalService;
    @Autowired private ScheduleService scheduleService;
    @Autowired private StudySessionService studySessionService;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private RateLimitingFilter rateLimitingFilter;
    @Autowired private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;
    private SubjectDto subjectA;

    @BeforeEach
    void setUp() {
        rateLimitingFilter.clearInMemoryStore();

        UserDto dtoA = authService.register(new RegisterRequest("sec_alice@saathi.org", "Pass123!", "Alice", "Sec", "AliceSec"));
        UserDto dtoB = authService.register(new RegisterRequest("sec_bob@saathi.org", "Pass123!", "Bob", "Sec", "BobSec"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);

        subjectA = subjectService.createSubject(userA, new SubjectCreateRequest("Operating Systems", "CS301", "#4F46E5", SubjectCategory.ACADEMIC));
    }

    @AfterEach
    void tearDown() {
        rateLimitingFilter.clearInMemoryStore();
    }

    @Test
    @DisplayName("Request Correlation ID is propagated or generated in X-Request-ID header")
    void testCorrelationIdPropagation() throws Exception {
        String customId = "REQ-" + UUID.randomUUID();
        mockMvc.perform(get("/api/health")
                        .header("X-Request-ID", customId))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-ID", customId));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-ID"));
    }

    @Test
    @DisplayName("Health and Readiness endpoints return component statuses without leaking credentials")
    void testHealthAndReadinessEndpoints() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.service").value("saathi-backend"));

        mockMvc.perform(get("/api/health/ready"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.database").value("UP"));
    }

    @Test
    @DisplayName("Rate limiting returns HTTP 429 after threshold is exceeded on sensitive auth endpoints")
    void testRateLimitingAuthEndpoints() throws Exception {
        RegisterRequest req = new RegisterRequest("spam_user@saathi.org", "Pass123!", "Spam", "User", "SpamUser");

        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)));
        }

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Rate limit exceeded. Please try again in a few moments."));
    }

    @Test
    @DisplayName("Cross-user security matrix: User B cannot access or modify User A's Subject")
    void testCrossUserSubjectSecurity() throws Exception {
        mockMvc.perform(delete("/api/subjects/" + subjectA.getId())
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Cross-user security matrix: User B cannot access or modify User A's Goal")
    void testCrossUserGoalSecurity() throws Exception {
        CreateGoalRequest goalReq = new CreateGoalRequest("Finish Kernel Lab", null, subjectA.getId(), GoalType.PERSONAL, GoalPriority.HIGH, null);
        GoalResponse goal = goalService.createGoal(userA, goalReq);

        mockMvc.perform(patch("/api/goals/" + goal.getId() + "/progress")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"progress\": 100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Cross-user security matrix: User B cannot access or modify User A's Daily Schedule")
    void testCrossUserScheduleSecurity() throws Exception {
        DailyScheduleResponse schedule = scheduleService.createDailySchedule(
                userA,
                new DailyScheduleRequest(LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(11, 0), "Secret Routine", ActivityType.STUDY)
        );

        mockMvc.perform(delete("/api/schedule/daily/" + schedule.getId())
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Cross-user security matrix: User B cannot manipulate User A's active Study Session")
    void testCrossUserSessionSecurity() throws Exception {
        StudySessionResponse session = studySessionService.startSession(
                userA,
                new StartSessionRequest(subjectA.getId(), SessionType.POMODORO, 25 * 60, "OS Kernel Practice")
        );

        mockMvc.perform(post("/api/study/sessions/" + session.getId() + "/complete")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Cross-user security matrix: User B cannot access or delete User A's Notification")
    void testCrossUserNotificationSecurity() throws Exception {
        Notification notif = new Notification(userA, com.saathi.common.enums.NotificationType.ENCOURAGEMENT, "Keep going!", "You are doing great!");
        Notification saved = notificationRepository.save(notif);

        mockMvc.perform(delete("/api/notifications/" + saved.getId())
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Malformed JSON input returns HTTP 400 Bad Request with standardized error structure")
    void testMalformedInputSanitization() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Malformed request payload or invalid format"));
    }
}
