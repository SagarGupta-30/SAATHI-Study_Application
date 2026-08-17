package com.saathi.reminder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.analytics.entity.StudyStreak;
import com.saathi.analytics.repository.StudyStreakRepository;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.*;
import com.saathi.goal.dto.CreateGoalRequest;
import com.saathi.goal.entity.Goal;
import com.saathi.goal.repository.GoalRepository;
import com.saathi.goal.service.GoalService;
import com.saathi.notification.repository.NotificationRepository;
import com.saathi.planning.dto.RescheduleDailyRequest;
import com.saathi.planning.service.DailyPlanningService;
import com.saathi.reminder.dto.ReminderPreferencesUpdateRequest;
import com.saathi.reminder.service.ReminderService;
import com.saathi.schedule.dto.DailyScheduleRequest;
import com.saathi.schedule.dto.TimetableEntryRequest;
import com.saathi.schedule.entity.DailySchedule;
import com.saathi.schedule.entity.TimetableEntry;
import com.saathi.schedule.repository.DailyScheduleRepository;
import com.saathi.schedule.repository.TimetableEntryRepository;
import com.saathi.schedule.service.ScheduleService;
import com.saathi.session.dto.StartSessionRequest;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.session.service.StudySessionService;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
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
class SmartRemindersAndPlanningIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private SubjectService subjectService;
    @Autowired private ScheduleService scheduleService;
    @Autowired private DailyScheduleRepository dailyScheduleRepository;
    @Autowired private TimetableEntryRepository timetableEntryRepository;
    @Autowired private GoalService goalService;
    @Autowired private GoalRepository goalRepository;
    @Autowired private StudySessionService studySessionService;
    @Autowired private StudySessionRepository studySessionRepository;
    @Autowired private StudyStreakRepository studyStreakRepository;
    @Autowired private ReminderService reminderService;
    @Autowired private DailyPlanningService dailyPlanningService;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;
    private SubjectDto mathSubject;

    @BeforeEach
    void setUp() {
        UserDto dtoA = authService.register(new RegisterRequest("remind_a@saathi.org", "Pass123!", "Alice", "Plan", "AlicePlan"));
        UserDto dtoB = authService.register(new RegisterRequest("remind_b@saathi.org", "Pass123!", "Bob", "Plan", "BobPlan"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();

        userA.setTimezone("Asia/Kolkata");
        userA = userRepository.save(userA);

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);

        mathSubject = subjectService.createSubject(userA, new SubjectCreateRequest("Calculus", "MATH201", "#4F46E5", SubjectCategory.ACADEMIC));
    }

    @Test
    @DisplayName("Upcoming schedule reminder (15m before) and duplicate prevention")
    void testUpcomingScheduleReminderAndDeduplication() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        // Schedule at 18:00–19:00
        var sReq = new DailyScheduleRequest(today, LocalTime.of(18, 0), LocalTime.of(19, 0), "DSA Practice", ActivityType.STUDY);
        sReq.setSubjectId(mathSubject.getId());
        scheduleService.createDailySchedule(userA, sReq);

        // Simulate evaluation at 17:48 (within 15 min window before 18:00)
        ZonedDateTime evalTime = today.atTime(17, 48).atZone(zone);
        int sent1 = reminderService.evaluateUserReminders(userA, evalTime.toInstant());
        assertEquals(1, sent1);

        // Verify notification created
        var notifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId());
        assertEquals(1, notifs.size());
        assertEquals(NotificationType.SCHEDULE_UPCOMING, notifs.get(0).getType());
        assertTrue(notifs.get(0).getTitle().contains("DSA Practice"));

        // Second run at 17:50 -> Idempotent check prevents duplicate
        int sent2 = reminderService.evaluateUserReminders(userA, today.atTime(17, 50).atZone(zone).toInstant());
        assertEquals(0, sent2);
        assertEquals(1, notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId()).size());
    }

    @Test
    @DisplayName("Schedule starting reminder at block start time")
    void testScheduleStartingReminder() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        var sReq = new DailyScheduleRequest(today, LocalTime.of(18, 0), LocalTime.of(19, 0), "DSA Practice", ActivityType.STUDY);
        sReq.setSubjectId(mathSubject.getId());
        scheduleService.createDailySchedule(userA, sReq);

        // Simulate evaluation at 18:05 (block has started)
        ZonedDateTime evalTime = today.atTime(18, 5).atZone(zone);
        int sent = reminderService.evaluateUserReminders(userA, evalTime.toInstant());
        assertTrue(sent >= 1);

        var notifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId());
        assertTrue(notifs.stream().anyMatch(n -> n.getType() == NotificationType.SCHEDULE_STARTING));
    }

    @Test
    @DisplayName("Missed schedule notification after block end time")
    void testMissedScheduleNotification() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        var sReq = new DailyScheduleRequest(today, LocalTime.of(14, 0), LocalTime.of(15, 0), "Chemistry Lab", ActivityType.STUDY);
        sReq.setSubjectId(mathSubject.getId());
        scheduleService.createDailySchedule(userA, sReq);

        // Simulate evaluation at 15:30 (block is ended and was never started)
        ZonedDateTime evalTime = today.atTime(15, 30).atZone(zone);
        int sent = reminderService.evaluateUserReminders(userA, evalTime.toInstant());
        assertTrue(sent >= 1);

        var notifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId());
        assertTrue(notifs.stream().anyMatch(n -> n.getType() == NotificationType.SCHEDULE_MISSED && n.getTitle().contains("Chemistry Lab")));
    }

    @Test
    @DisplayName("Goal due soon (24h before) and overdue goal notifications")
    void testGoalDueSoonAndOverdueReminders() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        // Goal due tomorrow
        Instant dueTomorrow = today.plusDays(1).atTime(18, 0).atZone(zone).toInstant();
        CreateGoalRequest g1Req = new CreateGoalRequest("Finish Linear Algebra", null, mathSubject.getId(), GoalType.PERSONAL, GoalPriority.HIGH, dueTomorrow);
        goalService.createGoal(userA, g1Req);

        // Goal overdue (due yesterday)
        Instant dueYesterday = today.minusDays(1).atTime(18, 0).atZone(zone).toInstant();
        CreateGoalRequest g2Req = new CreateGoalRequest("Physics Assignment", null, mathSubject.getId(), GoalType.PERSONAL, GoalPriority.HIGH, dueYesterday);
        goalService.createGoal(userA, g2Req);

        ZonedDateTime evalTime = today.atTime(10, 0).atZone(zone);
        int sent = reminderService.evaluateUserReminders(userA, evalTime.toInstant());
        assertTrue(sent >= 2);

        var notifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId());
        assertTrue(notifs.stream().anyMatch(n -> n.getType() == NotificationType.GOAL_DUE_SOON));
        assertTrue(notifs.stream().anyMatch(n -> n.getType() == NotificationType.GOAL_OVERDUE));
    }

    @Test
    @DisplayName("Streak reminder in evening when streak is active and 0 study today")
    void testStreakReminder() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        // Setup active streak
        StudyStreak streak = new StudyStreak(userA);
        streak.setCurrentStreakDays(5);
        streak.setLongestStreakDays(10);
        streak.setLastStudyDate(today.minusDays(1));
        studyStreakRepository.save(streak);

        // Simulate evaluation at 19:30 evening
        ZonedDateTime evalTime = today.atTime(19, 30).atZone(zone);
        int sent = reminderService.evaluateUserReminders(userA, evalTime.toInstant());
        assertTrue(sent >= 1);

        var notifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId());
        assertTrue(notifs.stream().anyMatch(n -> n.getType() == NotificationType.STUDY_STREAK && n.getMessage().contains("5-day")));
    }

    @Test
    @DisplayName("User preference toggles suppress reminders")
    void testReminderPreferencesSuppression() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        var sReq = new DailyScheduleRequest(today, LocalTime.of(18, 0), LocalTime.of(19, 0), "DSA", ActivityType.STUDY);
        scheduleService.createDailySchedule(userA, sReq);

        // Disable schedule reminders
        ReminderPreferencesUpdateRequest prefs = new ReminderPreferencesUpdateRequest();
        prefs.setScheduleRemindersEnabled(false);
        reminderService.updatePreferences(userA, prefs);

        ZonedDateTime evalTime = today.atTime(17, 48).atZone(zone);
        int sent = reminderService.evaluateUserReminders(userA, evalTime.toInstant());
        assertEquals(0, sent);
    }

    @Test
    @DisplayName("Quiet hours suppress reminders")
    void testQuietHoursSuppression() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        var sReq = new DailyScheduleRequest(today, LocalTime.of(23, 0), LocalTime.of(23, 45), "Late Study", ActivityType.STUDY);
        scheduleService.createDailySchedule(userA, sReq);

        // Default quiet hours: 22:00 to 07:00
        ZonedDateTime evalTime = today.atTime(22, 50).atZone(zone);
        int sent = reminderService.evaluateUserReminders(userA, evalTime.toInstant());
        assertEquals(0, sent); // Suppressed during quiet hours
    }

    @Test
    @DisplayName("Today Plan API returns next activity priority hierarchy")
    void testTodayPlanNextActivityHierarchy() throws Exception {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        // 1. Initially no schedule
        mockMvc.perform(get("/api/planning/today")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextActivity.type").value("NO_SCHEDULE"));

        // 2. Add an upcoming study block
        var s1 = scheduleService.createDailySchedule(userA, new DailyScheduleRequest(today, LocalTime.of(23, 0), LocalTime.of(23, 50), "Late Night Math", ActivityType.STUDY));

        mockMvc.perform(get("/api/planning/today")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextActivity.type").value("UPCOMING_STUDY"))
                .andExpect(jsonPath("$.data.nextActivity.title").value("Late Night Math"));

        // 3. Mark s1 IN_PROGRESS -> Priority becomes CURRENT_STUDY
        scheduleService.startDailySchedule(userA, s1.getId());

        mockMvc.perform(get("/api/planning/today")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextActivity.type").value("CURRENT_STUDY"))
                .andExpect(jsonPath("$.data.nextActivity.title").value("Late Night Math"));
    }

    @Test
    @DisplayName("Rescheduling daily schedule updates only daily entry leaving timetable untouched")
    void testReschedulingDailyScheduleOnly() throws Exception {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);
        com.saathi.common.enums.DayOfWeek dow = com.saathi.common.enums.DayOfWeek.valueOf(today.getDayOfWeek().name());

        // Create weekly timetable entry
        TimetableEntry tt = timetableEntryRepository.save(new TimetableEntry(userA, dow, LocalTime.of(16, 0), LocalTime.of(17, 0), "Weekly Routine"));

        // Generate daily schedule
        scheduleService.generateDailyScheduleForDate(userA, today);
        List<DailySchedule> dailies = dailyScheduleRepository.findByUserIdAndScheduleDate(userA.getId(), today);
        assertEquals(1, dailies.size());
        DailySchedule daily = dailies.get(0);
        assertEquals(LocalTime.of(16, 0), daily.getStartTime());

        // Reschedule daily to 19:00–20:00
        RescheduleDailyRequest req = new RescheduleDailyRequest(today, LocalTime.of(19, 0), LocalTime.of(20, 0));

        mockMvc.perform(post("/api/planning/reschedule/" + daily.getId())
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startTime").value("19:00:00"))
                .andExpect(jsonPath("$.data.endTime").value("20:00:00"));

        // Verify weekly timetable entry is STILL 16:00–17:00
        TimetableEntry refreshedTt = timetableEntryRepository.findById(tt.getId()).orElseThrow();
        assertEquals(LocalTime.of(16, 0), refreshedTt.getStartTime());
        assertEquals(LocalTime.of(17, 0), refreshedTt.getEndTime());
    }

    @Test
    @DisplayName("Cross-user planning security prevents unauthorized access")
    void testCrossUserSecurity() throws Exception {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(zone);

        var s1 = scheduleService.createDailySchedule(userA, new DailyScheduleRequest(today, LocalTime.of(10, 0), LocalTime.of(11, 0), "Alice Secret Study", ActivityType.STUDY));

        RescheduleDailyRequest req = new RescheduleDailyRequest(today, LocalTime.of(12, 0), LocalTime.of(13, 0));

        // User B cannot reschedule User A's schedule entry
        mockMvc.perform(post("/api/planning/reschedule/" + s1.getId())
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }
}
