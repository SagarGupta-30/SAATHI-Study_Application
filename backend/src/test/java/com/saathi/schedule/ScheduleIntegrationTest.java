package com.saathi.schedule;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.ActivityType;
import com.saathi.common.enums.DayOfWeek;
import com.saathi.common.enums.GoalPriority;
import com.saathi.common.enums.GoalType;
import com.saathi.common.enums.SessionType;
import com.saathi.common.enums.SubjectCategory;
import com.saathi.goal.dto.CreateGoalRequest;
import com.saathi.goal.dto.GoalResponse;
import com.saathi.goal.service.GoalService;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ScheduleIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private SubjectService subjectService;
    @Autowired private GoalService goalService;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;
    private SubjectDto subjectA;
    private SubjectDto subjectB;
    private GoalResponse goalA;

    @BeforeEach
    void setUp() {
        UserDto dtoA = authService.register(new RegisterRequest("schedusera@saathi.org", "Pass123!", "Sched", "A", "SchedA"));
        UserDto dtoB = authService.register(new RegisterRequest("scheduserb@saathi.org", "Pass123!", "Sched", "B", "SchedB"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);

        subjectA = subjectService.createSubject(userA, new SubjectCreateRequest("Operating Systems", "CS401", "#4F46E5", SubjectCategory.ACADEMIC));
        subjectB = subjectService.createSubject(userB, new SubjectCreateRequest("Chemistry", "CHEM101", "#10B981", SubjectCategory.ACADEMIC));

        CreateGoalRequest goalReq = new CreateGoalRequest();
        goalReq.setTitle("Master Process Synchronization");
        goalReq.setGoalType(GoalType.PERSONAL);
        goalReq.setPriority(GoalPriority.HIGH);
        goalReq.setSubjectId(subjectA.getId());
        goalA = goalService.createGoal(userA, goalReq);
    }

    // =========================================================================
    // 1. TIMETABLE TESTS
    // =========================================================================

    @Test
    @DisplayName("Create valid Timetable Entry")
    void testCreateTimetableEntry() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "MONDAY",
                "startTime", "09:00",
                "endTime", "10:30",
                "title", "OS Lecture",
                "activityType", "CLASS",
                "subjectId", subjectA.getId().toString(),
                "notes", "Room 402"
        ));

        mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("OS Lecture"))
                .andExpect(jsonPath("$.data.dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$.data.startTime").value("09:00:00"))
                .andExpect(jsonPath("$.data.endTime").value("10:30:00"))
                .andExpect(jsonPath("$.data.durationMinutes").value(90))
                .andExpect(jsonPath("$.data.active").value(true))
                .andExpect(jsonPath("$.data.subject.name").value("Operating Systems"));
    }

    @Test
    @DisplayName("Reject overlapping Timetable Entry on same weekday (409 Conflict)")
    void testRejectOverlappingTimetableEntry() throws Exception {
        // Create first entry: Monday 09:00 - 11:00
        String first = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "MONDAY",
                "startTime", "09:00",
                "endTime", "11:00",
                "title", "Morning Study",
                "activityType", "STUDY"
        ));
        mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(first))
                .andExpect(status().isCreated());

        // Overlapping entry: Monday 10:00 - 12:00 -> 409 Conflict
        String overlap = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "MONDAY",
                "startTime", "10:00",
                "endTime", "12:00",
                "title", "Conflict Study",
                "activityType", "STUDY"
        ));
        mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overlap))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Allow adjacent Timetable Entries (e.g. 09:00-10:00 and 10:00-11:00)")
    void testAllowAdjacentTimetableEntries() throws Exception {
        String first = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "TUESDAY",
                "startTime", "09:00",
                "endTime", "10:00",
                "title", "Math Study",
                "activityType", "STUDY"
        ));
        mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(first))
                .andExpect(status().isCreated());

        String adjacent = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "TUESDAY",
                "startTime", "10:00",
                "endTime", "11:00",
                "title", "Physics Study",
                "activityType", "STUDY"
        ));
        mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adjacent))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Reject invalid Timetable Entry where start >= end")
    void testRejectInvalidTimetableTimeRange() throws Exception {
        String invalid = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "WEDNESDAY",
                "startTime", "14:00",
                "endTime", "13:00",
                "title", "Invalid Times",
                "activityType", "STUDY"
        ));
        mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Toggle Timetable Entry active status")
    void testToggleTimetableEntry() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "THURSDAY",
                "startTime", "18:00",
                "endTime", "19:00",
                "title", "Evening Exercise",
                "activityType", "EXERCISE"
        ));
        MvcResult res = mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("id").asText();

        // Toggle to inactive
        mockMvc.perform(patch("/api/schedule/timetable/" + id + "/toggle")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        // Toggle back to active
        mockMvc.perform(patch("/api/schedule/timetable/" + id + "/toggle")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    @DisplayName("Delete Timetable Entry")
    void testDeleteTimetableEntry() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "FRIDAY",
                "startTime", "15:00",
                "endTime", "16:00",
                "title", "Friday Reading",
                "activityType", "STUDY"
        ));
        MvcResult res = mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("id").asText();

        mockMvc.perform(delete("/api/schedule/timetable/" + id)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("Reject mutating another user's timetable entry")
    void testRejectMutatingOtherUserTimetableEntry() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "FRIDAY",
                "startTime", "12:00",
                "endTime", "13:00",
                "title", "User A Friday Lunch",
                "activityType", "MEAL"
        ));
        MvcResult res = mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("id").asText();

        // User B attempts to delete User A's entry
        mockMvc.perform(delete("/api/schedule/timetable/" + id)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Timetable entry not found or access denied"));
    }

    // =========================================================================
    // 2. DAILY SCHEDULE TESTS
    // =========================================================================

    @Test
    @DisplayName("Create valid Daily Schedule with Subject and Goal")
    void testCreateDailySchedule() throws Exception {
        String dateStr = LocalDate.now().plusDays(1).toString();
        String body = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", dateStr,
                "startTime", "14:00",
                "endTime", "15:30",
                "title", "OS Concurrency Review",
                "activityType", "STUDY",
                "subjectId", subjectA.getId().toString(),
                "goalId", goalA.getId().toString(),
                "notes", "Chapters 5 & 6"
        ));

        mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("OS Concurrency Review"))
                .andExpect(jsonPath("$.data.status").value("PLANNED"))
                .andExpect(jsonPath("$.data.plannedDurationMinutes").value(90))
                .andExpect(jsonPath("$.data.subject.id").value(subjectA.getId().toString()))
                .andExpect(jsonPath("$.data.goalId").value(goalA.getId().toString()));
    }

    @Test
    @DisplayName("Reject overlapping Daily Schedule on same date (409 Conflict)")
    void testRejectOverlappingDailySchedule() throws Exception {
        String dateStr = LocalDate.now().plusDays(2).toString();
        String first = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", dateStr,
                "startTime", "10:00",
                "endTime", "12:00",
                "title", "Deep Work Block",
                "activityType", "STUDY"
        ));
        mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(first))
                .andExpect(status().isCreated());

        // Overlapping: 11:00 - 13:00 on same date
        String overlap = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", dateStr,
                "startTime", "11:00",
                "endTime", "13:00",
                "title", "Conflict Block",
                "activityType", "STUDY"
        ));
        mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overlap))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Reject Daily Schedule referencing another user's subject")
    void testRejectOtherUserSubjectInDailySchedule() throws Exception {
        String dateStr = LocalDate.now().plusDays(1).toString();
        String body = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", dateStr,
                "startTime", "10:00",
                "endTime", "11:00",
                "title", "Hacked Subject",
                "activityType", "STUDY",
                "subjectId", subjectB.getId().toString()
        ));

        mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Subject not found or access denied"));
    }

    @Test
    @DisplayName("Daily Schedule State Transitions: PLANNED -> IN_PROGRESS -> COMPLETED")
    void testDailyScheduleLifecycleTransitions() throws Exception {
        String dateStr = LocalDate.now().toString();
        String body = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", dateStr,
                "startTime", "16:00",
                "endTime", "17:00",
                "title", "Algorithm Practice",
                "activityType", "STUDY"
        ));
        MvcResult res = mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("id").asText();

        // 1. Start: PLANNED -> IN_PROGRESS
        mockMvc.perform(post("/api/schedule/daily/" + id + "/start")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        // 2. Complete: IN_PROGRESS -> COMPLETED
        mockMvc.perform(post("/api/schedule/daily/" + id + "/complete")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // 3. Attempting to start already COMPLETED entry -> 409 Conflict
        mockMvc.perform(post("/api/schedule/daily/" + id + "/start")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Daily Schedule Skip and Cancel Transitions")
    void testDailyScheduleSkipAndCancel() throws Exception {
        String dateStr = LocalDate.now().toString();

        // Test Skip
        String body1 = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", dateStr,
                "startTime", "19:00",
                "endTime", "20:00",
                "title", "Gym Workout",
                "activityType", "EXERCISE"
        ));
        MvcResult res1 = mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body1))
                .andExpect(status().isCreated())
                .andReturn();
        String id1 = objectMapper.readTree(res1.getResponse().getContentAsString()).get("data").get("id").asText();

        mockMvc.perform(post("/api/schedule/daily/" + id1 + "/skip")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SKIPPED"));

        // Test Cancel
        String body2 = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", dateStr,
                "startTime", "20:30",
                "endTime", "21:30",
                "title", "Evening Class",
                "activityType", "CLASS"
        ));
        MvcResult res2 = mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body2))
                .andExpect(status().isCreated())
                .andReturn();
        String id2 = objectMapper.readTree(res2.getResponse().getContentAsString()).get("data").get("id").asText();

        mockMvc.perform(post("/api/schedule/daily/" + id2 + "/cancel")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    // =========================================================================
    // 3. GENERATION FROM TIMETABLE TESTS
    // =========================================================================

    @Test
    @DisplayName("Idempotently generate Daily Schedule from Timetable without duplication")
    void testDailyScheduleGenerationFromTimetable() throws Exception {
        // Calculate date of next Monday
        LocalDate nextMonday = LocalDate.now();
        while (nextMonday.getDayOfWeek() != java.time.DayOfWeek.MONDAY) {
            nextMonday = nextMonday.plusDays(1);
        }

        // Create active timetable entry for MONDAY
        String ttBody = objectMapper.writeValueAsString(Map.of(
                "dayOfWeek", "MONDAY",
                "startTime", "08:00",
                "endTime", "09:30",
                "title", "Monday Morning DSA",
                "activityType", "STUDY",
                "subjectId", subjectA.getId().toString()
        ));
        mockMvc.perform(post("/api/schedule/timetable")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ttBody))
                .andExpect(status().isCreated());

        // 1. First retrieval for next Monday -> should auto-generate the daily schedule
        mockMvc.perform(get("/api/schedule/daily?date=" + nextMonday)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.schedules[0].title").value("Monday Morning DSA"))
                .andExpect(jsonPath("$.data.schedules[0].status").value("PLANNED"))
                .andExpect(jsonPath("$.data.summary.totalBlocks").value(1));

        // 2. Second retrieval -> should NOT create duplicate daily entries
        mockMvc.perform(get("/api/schedule/daily?date=" + nextMonday)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.schedules.length()").value(1))
                .andExpect(jsonPath("$.data.summary.totalBlocks").value(1));
    }

    // =========================================================================
    // 4. PLANNED VS ACTUAL & ADHERENCE METRICS
    // =========================================================================

    @Test
    @DisplayName("Calculate Planned vs Actual Study Duration and Adherence %")
    void testPlannedVsActualAdherenceMetrics() throws Exception {
        String today = LocalDate.now().toString();

        // 1. Create a 60-min STUDY block
        String block1 = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", today,
                "startTime", "10:00",
                "endTime", "11:00",
                "title", "Block 1",
                "activityType", "STUDY"
        ));
        MvcResult res1 = mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(block1))
                .andExpect(status().isCreated())
                .andReturn();
        String id1 = objectMapper.readTree(res1.getResponse().getContentAsString()).get("data").get("id").asText();

        // 2. Create a 60-min STUDY block
        String block2 = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", today,
                "startTime", "11:00",
                "endTime", "12:00",
                "title", "Block 2",
                "activityType", "STUDY"
        ));
        mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(block2))
                .andExpect(status().isCreated());

        // Mark block 1 complete (60 min completed out of 120 min planned = 50.0% adherence)
        mockMvc.perform(post("/api/schedule/daily/" + id1 + "/complete")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        // Verify summary
        mockMvc.perform(get("/api/schedule/daily/summary?date=" + today)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plannedStudyDurationMinutes").value(120))
                .andExpect(jsonPath("$.data.completedStudyBlocks").value(1))
                .andExpect(jsonPath("$.data.totalStudyBlocks").value(2))
                .andExpect(jsonPath("$.data.adherencePercentage").value(50.0));
    }

    // =========================================================================
    // 5. STUDY SESSION LINKAGE TEST
    // =========================================================================

    @Test
    @DisplayName("Link Study Session to Daily Schedule block and auto-complete on session finish")
    void testStudySessionDailyScheduleLinkage() throws Exception {
        String today = LocalDate.now().toString();
        String schedBody = objectMapper.writeValueAsString(Map.of(
                "scheduleDate", today,
                "startTime", "15:00",
                "endTime", "16:00",
                "title", "Scheduled Focus Block",
                "activityType", "STUDY",
                "subjectId", subjectA.getId().toString()
        ));
        MvcResult schedRes = mockMvc.perform(post("/api/schedule/daily")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(schedBody))
                .andExpect(status().isCreated())
                .andReturn();
        String schedId = objectMapper.readTree(schedRes.getResponse().getContentAsString()).get("data").get("id").asText();

        // Start focus session linked to this schedule block
        StartSessionRequest startReq = new StartSessionRequest(
                subjectA.getId(),
                SessionType.POMODORO,
                1500,
                "Focus on scheduled block"
        );
        startReq.setDailyScheduleId(java.util.UUID.fromString(schedId));

        MvcResult sessRes = mockMvc.perform(post("/api/study/sessions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn();

        String sessId = objectMapper.readTree(sessRes.getResponse().getContentAsString()).get("data").get("id").asText();

        // Verify daily schedule is now IN_PROGRESS
        mockMvc.perform(get("/api/schedule/daily/" + schedId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        // Complete the focus session
        mockMvc.perform(post("/api/study/sessions/" + sessId + "/complete")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        // Verify daily schedule is now COMPLETED
        mockMvc.perform(get("/api/schedule/daily/" + schedId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }
}
