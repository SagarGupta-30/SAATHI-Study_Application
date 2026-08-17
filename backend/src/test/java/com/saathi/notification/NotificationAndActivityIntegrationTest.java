package com.saathi.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.activity.dto.ActivityEventDto;
import com.saathi.activity.repository.ActivityEventRepository;
import com.saathi.activity.service.ActivityService;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.*;
import com.saathi.goal.dto.CreateGoalRequest;
import com.saathi.goal.dto.GoalResponse;
import com.saathi.goal.service.GoalService;
import com.saathi.notification.entity.Notification;
import com.saathi.notification.repository.NotificationRepository;
import com.saathi.notification.service.NotificationService;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class NotificationAndActivityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private PartnerService partnerService;
    @Autowired private SubjectService subjectService;
    @Autowired private com.saathi.subject.repository.SubjectRepository subjectRepository;
    @Autowired private StudySessionService studySessionService;
    @Autowired private StudySessionRepository studySessionRepository;
    @Autowired private GoalService goalService;
    @Autowired private ScheduleService scheduleService;
    @Autowired private NotificationService notificationService;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private ActivityService activityService;
    @Autowired private ActivityEventRepository activityEventRepository;
    @Autowired private UserPrivacyService userPrivacyService;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;
    private SubjectDto mathSubject;

    @BeforeEach
    void setUp() {
        UserDto dtoA = authService.register(new RegisterRequest("notif_a@saathi.org", "Pass123!", "Alice", "Notif", "AliceNotif"));
        UserDto dtoB = authService.register(new RegisterRequest("notif_b@saathi.org", "Pass123!", "Bob", "Notif", "BobNotif"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);

        mathSubject = subjectService.createSubject(userA, new SubjectCreateRequest("Calculus", "MATH201", "#4F46E5", SubjectCategory.ACADEMIC));
    }

    @Test
    @DisplayName("Partner request and accept create persistent notifications and activity events")
    void testPartnerRequestAndAcceptNotifications() throws Exception {
        // User A sends request to User B
        var req = partnerService.sendRequest(userA, new SendPartnerRequest(userB.getId()));

        // User B checks unread count -> 1
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(1));

        // User B lists notifications
        mockMvc.perform(get("/api/notifications?unread=true")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].type").value("PARTNER_REQUEST"))
                .andExpect(jsonPath("$.data.content[0].actorDisplayName").value("AliceNotif"));

        // User B accepts request
        partnerService.acceptRequest(userB, req.getId());

        // User A checks notifications -> PARTNER_ACCEPTED
        mockMvc.perform(get("/api/notifications?unread=true")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].type").value("PARTNER_ACCEPTED"));

        // Both have PARTNER_CONNECTED activity
        var actA = activityService.getRecentActivities(userA, 5);
        assertFalse(actA.isEmpty());
        assertEquals(ActivityEventType.PARTNER_CONNECTED, actA.get(0).getEventType());
    }

    @Test
    @DisplayName("Notification mark as read, read all, and delete operations")
    void testNotificationReadAndLifecycle() throws Exception {
        var n1 = notificationService.createNotification(userA, userB, NotificationType.GOAL_REMINDER, "Reminder 1", "Finish chapter", null, "GOAL");
        var n2 = notificationService.createNotification(userA, userB, NotificationType.SCHEDULE_REMINDER, "Reminder 2", "Math class starts", null, "SCHEDULE");

        assertEquals(2, notificationService.getUnreadCount(userA).getUnreadCount());

        // Mark n1 as read
        mockMvc.perform(post("/api/notifications/" + n1.getId() + "/read")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.read").value(true));

        assertEquals(1, notificationService.getUnreadCount(userA).getUnreadCount());

        // Mark all as read
        mockMvc.perform(post("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.markedReadCount").value(1));

        assertEquals(0, notificationService.getUnreadCount(userA).getUnreadCount());

        // Delete n2
        mockMvc.perform(delete("/api/notifications/" + n2.getId())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        assertEquals(1, notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId()).size());
    }

    @Test
    @DisplayName("Study session completion records FOCUS_SESSION_COMPLETED activity and deduplicates")
    void testStudySessionActivity() {
        StudySession session = new StudySession(userA, subjectRepository.findById(mathSubject.getId()).get(), SessionType.POMODORO, 1500, "Integrals");
        session.setStatus(SessionStatus.RUNNING);
        session = studySessionRepository.save(session);

        studySessionService.completeSession(userA, session.getId());

        List<ActivityEventDto> activities = activityService.getRecentActivities(userA, 5);
        assertFalse(activities.isEmpty());
        assertEquals(ActivityEventType.FOCUS_SESSION_COMPLETED, activities.get(0).getEventType());

        // Recording duplicate for same session ID is prevented
        var dup = activityService.recordActivity(userA, null, ActivityEventType.FOCUS_SESSION_COMPLETED, "Duplicate", session.getId(), "STUDY_SESSION", null);
        assertNull(dup);
    }

    @Test
    @DisplayName("Goal completion records GOAL_COMPLETED activity")
    void testGoalActivity() {
        CreateGoalRequest req = new CreateGoalRequest("Finish Linear Algebra Notes", "Chapters 1 to 4", mathSubject.getId(), GoalType.PERSONAL, GoalPriority.HIGH, null);
        GoalResponse goal = goalService.createGoal(userA, req);

        goalService.completeGoal(userA, goal.getId());

        List<ActivityEventDto> activities = activityService.getRecentActivities(userA, 5);
        boolean found = activities.stream().anyMatch(a -> a.getEventType() == ActivityEventType.GOAL_COMPLETED && a.getDescription().contains("Finish Linear Algebra"));
        assertTrue(found);
    }

    @Test
    @DisplayName("Schedule block complete and skip record activities")
    void testScheduleActivity() {
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));

        var req1 = new DailyScheduleRequest(today, LocalTime.of(8, 0), LocalTime.of(9, 0), "Calculus Class", ActivityType.CLASS);
        req1.setSubjectId(mathSubject.getId());
        var s1 = scheduleService.createDailySchedule(userA, req1);
        scheduleService.completeDailySchedule(userA, s1.getId());

        var req2 = new DailyScheduleRequest(today, LocalTime.of(10, 0), LocalTime.of(11, 0), "Review Session", ActivityType.STUDY);
        req2.setSubjectId(mathSubject.getId());
        var s2 = scheduleService.createDailySchedule(userA, req2);
        scheduleService.skipDailySchedule(userA, s2.getId());

        List<ActivityEventDto> activities = activityService.getRecentActivities(userA, 5);
        assertTrue(activities.stream().anyMatch(a -> a.getEventType() == ActivityEventType.SCHEDULE_COMPLETED));
        assertTrue(activities.stream().anyMatch(a -> a.getEventType() == ActivityEventType.SCHEDULE_SKIPPED));
    }

    @Test
    @DisplayName("Partner activity endpoint respects privacy masking")
    void testPartnerActivityPrivacyMasking() throws Exception {
        // Connect Alice and Bob
        var req = partnerService.sendRequest(userA, new SendPartnerRequest(userB.getId()));
        partnerService.acceptRequest(userB, req.getId());

        // Alice completes a focus session
        StudySession s = new StudySession(userA, subjectRepository.findById(mathSubject.getId()).get(), SessionType.POMODORO, 1800, "Math");
        s.setStatus(SessionStatus.RUNNING);
        s = studySessionRepository.save(s);
        studySessionService.completeSession(userA, s.getId());

        // 1. When sessionVisibility is default (PARTNERS), Bob sees detail
        mockMvc.perform(get("/api/activity/partner/" + userA.getId())
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].description").isNotEmpty());

        // 2. Alice sets sessionVisibility to PRIVATE
        UserPrivacySettingsUpdateRequest priv = new UserPrivacySettingsUpdateRequest();
        priv.setSessionVisibility(ScheduleVisibility.PRIVATE);
        userPrivacyService.updatePrivacySettings(userA, priv);

        // Bob now receives masked description
        mockMvc.perform(get("/api/activity/partner/" + userA.getId())
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].description").value("Completed a study session."));
    }
}
