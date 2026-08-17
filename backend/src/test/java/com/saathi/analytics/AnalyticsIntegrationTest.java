package com.saathi.analytics;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.analytics.dto.*;
import com.saathi.analytics.service.AnalyticsService;
import com.saathi.analytics.service.StudyStreakService;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.*;
import com.saathi.partner.dto.SendPartnerRequest;
import com.saathi.partner.service.PartnerService;
import com.saathi.schedule.dto.DailyScheduleRequest;
import com.saathi.schedule.service.ScheduleService;
import com.saathi.session.dto.StartSessionRequest;
import com.saathi.session.dto.StudySessionResponse;
import com.saathi.session.entity.StudySession;
import com.saathi.session.repository.StudySessionRepository;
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

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AnalyticsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private PartnerService partnerService;
    @Autowired private SubjectService subjectService;
    @Autowired private com.saathi.subject.repository.SubjectRepository subjectRepository;
    @Autowired private StudySessionService studySessionService;
    @Autowired private StudySessionRepository studySessionRepository;
    @Autowired private ScheduleService scheduleService;
    @Autowired private StudyStreakService streakService;
    @Autowired private AnalyticsService analyticsService;
    @Autowired private UserPrivacyService userPrivacyService;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;
    private SubjectDto mathSubject;
    private SubjectDto csSubject;

    @BeforeEach
    void setUp() {
        UserDto dtoA = authService.register(new RegisterRequest("analytics_a@saathi.org", "Pass123!", "Alice", "Ana", "AliceAna"));
        UserDto dtoB = authService.register(new RegisterRequest("analytics_b@saathi.org", "Pass123!", "Bob", "Ana", "BobAna"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);

        mathSubject = subjectService.createSubject(userA, new SubjectCreateRequest("Calculus", "MATH101", "#4F46E5", SubjectCategory.ACADEMIC));
        csSubject = subjectService.createSubject(userA, new SubjectCreateRequest("Operating Systems", "CS401", "#10B981", SubjectCategory.ACADEMIC));

        // Connect Alice and Bob
        var req = partnerService.sendRequest(userA, new SendPartnerRequest(userB.getId()));
        partnerService.acceptRequest(userB, req.getId());
    }

    @Test
    @DisplayName("Overview returns accurate study seconds, sessions, adherence, and streak")
    void testAnalyticsOverview() throws Exception {
        // Complete a session for Math (1800s)
        StudySession s1 = new StudySession(userA, subjectRepository.findById(mathSubject.getId()).get(), SessionType.POMODORO, 1800, "Derivatives");
        s1.setStatus(SessionStatus.COMPLETED);
        s1.setActualDurationSeconds(1800);
        s1.setStartedAt(Instant.now());
        s1.setCompletedAt(Instant.now());
        studySessionRepository.save(s1);

        // Create a scheduled study block and complete it
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));
        var req = new DailyScheduleRequest(today, LocalTime.of(9, 0), LocalTime.of(10, 0), "Math study", ActivityType.STUDY);
        req.setSubjectId(mathSubject.getId());
        var sched = scheduleService.createDailySchedule(userA, req);
        scheduleService.completeDailySchedule(userA, sched.getId());

        mockMvc.perform(get("/api/analytics/overview?range=7D")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalStudySeconds").value(1800))
                .andExpect(jsonPath("$.data.completedSessions").value(1))
                .andExpect(jsonPath("$.data.scheduleAdherencePercentage").value(100))
                .andExpect(jsonPath("$.data.currentStreak").value(1));
    }

    @Test
    @DisplayName("Study trend returns daily data points for selected date range")
    void testStudyTrend() throws Exception {
        StudySession s1 = new StudySession(userA, subjectRepository.findById(csSubject.getId()).get(), SessionType.POMODORO, 2400, "Kernel Threads");
        s1.setStatus(SessionStatus.COMPLETED);
        s1.setActualDurationSeconds(2400);
        s1.setStartedAt(Instant.now());
        s1.setCompletedAt(Instant.now());
        studySessionRepository.save(s1);

        mockMvc.perform(get("/api/analytics/study-trend?range=7D")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalStudySeconds").value(2400))
                .andExpect(jsonPath("$.data.dailyPoints.length()").value(7));
    }

    @Test
    @DisplayName("Subject breakdown computes accurate percentages and counts")
    void testSubjectBreakdown() throws Exception {
        // 1800s Math
        StudySession s1 = new StudySession(userA, subjectRepository.findById(mathSubject.getId()).get(), SessionType.POMODORO, 1800, "Math");
        s1.setStatus(SessionStatus.COMPLETED);
        s1.setActualDurationSeconds(1800);
        s1.setStartedAt(Instant.now());
        s1.setCompletedAt(Instant.now());
        studySessionRepository.save(s1);

        // 3600s CS
        StudySession s2 = new StudySession(userA, subjectRepository.findById(csSubject.getId()).get(), SessionType.POMODORO, 3600, "OS");
        s2.setStatus(SessionStatus.COMPLETED);
        s2.setActualDurationSeconds(3600);
        s2.setStartedAt(Instant.now());
        s2.setCompletedAt(Instant.now());
        studySessionRepository.save(s2);

        mockMvc.perform(get("/api/analytics/subjects?range=30D")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalStudySeconds").value(5400))
                .andExpect(jsonPath("$.data.subjects[0].subjectName").value("Operating Systems"))
                .andExpect(jsonPath("$.data.subjects[0].totalSeconds").value(3600))
                .andExpect(jsonPath("$.data.subjects[0].percentage").value(66.7))
                .andExpect(jsonPath("$.data.subjects[1].subjectName").value("Calculus"))
                .andExpect(jsonPath("$.data.subjects[1].totalSeconds").value(1800))
                .andExpect(jsonPath("$.data.subjects[1].percentage").value(33.3));
    }

    @Test
    @DisplayName("Study streak calculation handles consecutive days and gaps")
    void testStudyStreakCalculation() {
        ZoneId zone = ZoneId.of("UTC");
        LocalDate today = LocalDate.now(zone);

        // Day 1: Session 2 days ago
        StudySession s1 = new StudySession(userA, subjectRepository.findById(mathSubject.getId()).get(), SessionType.POMODORO, 1500, "Test");
        s1.setStatus(SessionStatus.COMPLETED);
        s1.setActualDurationSeconds(1500);
        s1.setStartedAt(today.minusDays(2).atTime(10, 0).atZone(zone).toInstant());
        s1.setCompletedAt(today.minusDays(2).atTime(10, 25).atZone(zone).toInstant());
        studySessionRepository.save(s1);

        // Day 2: Session yesterday
        StudySession s2 = new StudySession(userA, subjectRepository.findById(mathSubject.getId()).get(), SessionType.POMODORO, 1500, "Test");
        s2.setStatus(SessionStatus.COMPLETED);
        s2.setActualDurationSeconds(1500);
        s2.setStartedAt(today.minusDays(1).atTime(10, 0).atZone(zone).toInstant());
        s2.setCompletedAt(today.minusDays(1).atTime(10, 25).atZone(zone).toInstant());
        studySessionRepository.save(s2);

        // Day 3: Session today
        StudySession s3 = new StudySession(userA, subjectRepository.findById(mathSubject.getId()).get(), SessionType.POMODORO, 1500, "Test");
        s3.setStatus(SessionStatus.COMPLETED);
        s3.setActualDurationSeconds(1500);
        s3.setStartedAt(today.atTime(10, 0).atZone(zone).toInstant());
        s3.setCompletedAt(today.atTime(10, 25).atZone(zone).toInstant());
        studySessionRepository.save(s3);

        StreakResponse streak = streakService.calculateAndSaveStreak(userA);
        assertEquals(3, streak.getCurrentStreakDays());
        assertEquals(3, streak.getLongestStreakDays());
        assertTrue(streak.isStreakActiveToday());
    }

    @Test
    @DisplayName("Schedule adherence calculates planned vs completed study blocks accurately")
    void testScheduleAnalytics() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));

        // Block 1: 60m Study (COMPLETED)
        var req1 = new DailyScheduleRequest(today, LocalTime.of(9, 0), LocalTime.of(10, 0), "Study block 1", ActivityType.STUDY);
        req1.setSubjectId(mathSubject.getId());
        var s1 = scheduleService.createDailySchedule(userA, req1);
        scheduleService.completeDailySchedule(userA, s1.getId());

        // Block 2: 60m Assignment (SKIPPED)
        var req2 = new DailyScheduleRequest(today, LocalTime.of(10, 30), LocalTime.of(11, 30), "Assignment block", ActivityType.ASSIGNMENT);
        req2.setSubjectId(mathSubject.getId());
        var s2 = scheduleService.createDailySchedule(userA, req2);
        scheduleService.skipDailySchedule(userA, s2.getId());

        // Block 3: 30m Break (Non-study, ignored in adherence calculation)
        var req3 = new DailyScheduleRequest(today, LocalTime.of(12, 0), LocalTime.of(12, 30), "Lunch break", ActivityType.BREAK);
        scheduleService.createDailySchedule(userA, req3);

        mockMvc.perform(get("/api/analytics/schedule?range=7D")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plannedStudySeconds").value(7200)) // 60m + 60m = 120m = 7200s
                .andExpect(jsonPath("$.data.completedPlannedStudySeconds").value(3600)) // 60m = 3600s
                .andExpect(jsonPath("$.data.completedBlocks").value(1))
                .andExpect(jsonPath("$.data.skippedBlocks").value(1))
                .andExpect(jsonPath("$.data.scheduleAdherencePercentage").value(50));
    }

    @Test
    @DisplayName("Partner analytics requires active partnership and obeys stats privacy")
    void testPartnerAnalyticsSecurity() throws Exception {
        // Bob accesses Alice's partner analytics -> Allowed
        mockMvc.perform(get("/api/analytics/partner/" + userA.getId() + "?range=30D")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.partnerDisplayName").value("AliceAna"));

        // Alice sets statsVisibility to PRIVATE
        UserPrivacySettingsUpdateRequest privacyReq = new UserPrivacySettingsUpdateRequest();
        privacyReq.setStatsVisibility(ScheduleVisibility.PRIVATE);
        userPrivacyService.updatePrivacySettings(userA, privacyReq);

        // Bob accesses Alice's analytics now -> 403 Forbidden
        mockMvc.perform(get("/api/analytics/partner/" + userA.getId() + "?range=30D")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());
    }
}
