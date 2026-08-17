package com.saathi.goal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.GoalType;
import com.saathi.common.enums.GoalPriority;
import com.saathi.common.enums.SubjectCategory;
import com.saathi.goal.dto.CreateGoalRequest;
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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GoalIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private SubjectService subjectService;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;
    private SubjectDto subjectA;
    private SubjectDto subjectB;

    @BeforeEach
    void setUp() {
        UserDto dtoA = authService.register(new RegisterRequest("goalusera@saathi.org", "Pass123!", "Goal", "A", "GoalA"));
        UserDto dtoB = authService.register(new RegisterRequest("goaluserb@saathi.org", "Pass123!", "Goal", "B", "GoalB"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);

        subjectA = subjectService.createSubject(userA, new SubjectCreateRequest("Data Structures", "CS201", "#4F46E5", SubjectCategory.ACADEMIC));
        subjectB = subjectService.createSubject(userB, new SubjectCreateRequest("Physics", "PHYS101", "#10B981", SubjectCategory.ACADEMIC));
    }

    // ─── CREATE ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Create valid personal goal")
    void testCreateValidGoal() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "title", "Complete Linked List chapter",
                "goalType", "PERSONAL",
                "priority", "HIGH",
                "subjectId", subjectA.getId().toString(),
                "targetDate", Instant.now().plus(7, ChronoUnit.DAYS).toString()
        ));

        mockMvc.perform(post("/api/goals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("Complete Linked List chapter"))
                .andExpect(jsonPath("$.data.status").value("TODO"))
                .andExpect(jsonPath("$.data.progress").value(0))
                .andExpect(jsonPath("$.data.priority").value("HIGH"))
                .andExpect(jsonPath("$.data.subject.id").value(subjectA.getId().toString()));
    }

    @Test
    @DisplayName("Create goal with blank title should return 400")
    void testCreateGoalWithBlankTitle() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "title", "",
                "goalType", "PERSONAL",
                "priority", "MEDIUM"
        ));

        mockMvc.perform(post("/api/goals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Create goal with another user's subject should return 400")
    void testCreateGoalWithOtherUserSubject() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "title", "Steal Subject Goal",
                "goalType", "PERSONAL",
                "priority", "MEDIUM",
                "subjectId", subjectB.getId().toString()
        ));

        mockMvc.perform(post("/api/goals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Subject not found or access denied"));
    }

    @Test
    @DisplayName("Create DAILY and WEEKLY goals")
    void testCreateDailyAndWeeklyGoals() throws Exception {
        String dailyBody = objectMapper.writeValueAsString(Map.of(
                "title", "Solve 5 problems today",
                "goalType", "DAILY",
                "priority", "HIGH"
        ));

        mockMvc.perform(post("/api/goals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dailyBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.goalType").value("DAILY"));

        String weeklyBody = objectMapper.writeValueAsString(Map.of(
                "title", "Complete chapter 3-5 this week",
                "goalType", "WEEKLY",
                "priority", "MEDIUM"
        ));

        mockMvc.perform(post("/api/goals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(weeklyBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.goalType").value("WEEKLY"));
    }

    // ─── READ ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("List own goals with pagination")
    void testListOwnGoals() throws Exception {
        createGoalForUserA("Goal 1");
        createGoalForUserA("Goal 2");

        mockMvc.perform(get("/api/goals")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.totalElements").value(2));
    }

    @Test
    @DisplayName("Access another user's goal by ID should be blocked")
    void testAccessOtherUserGoalById() throws Exception {
        // Create goal for user A
        MvcResult result = createGoalForUserA("Private Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        // User B tries to access it
        mockMvc.perform(get("/api/goals/" + goalId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Goal not found or access denied"));
    }

    @Test
    @DisplayName("Today's goals endpoint returns active DAILY and WEEKLY goals")
    void testTodaysGoals() throws Exception {
        // Create a DAILY goal
        String body = objectMapper.writeValueAsString(Map.of(
                "title", "Daily study goal",
                "goalType", "DAILY",
                "priority", "HIGH"
        ));
        mockMvc.perform(post("/api/goals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/goals/today")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.goals").isArray())
                .andExpect(jsonPath("$.data.totalCount").value(1));
    }

    // ─── UPDATE ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Update goal title and priority")
    void testUpdateGoal() throws Exception {
        MvcResult result = createGoalForUserA("Original Title");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        String updateBody = objectMapper.writeValueAsString(Map.of(
                "title", "Updated Title",
                "priority", "LOW"
        ));

        mockMvc.perform(patch("/api/goals/" + goalId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Updated Title"))
                .andExpect(jsonPath("$.data.priority").value("LOW"));
    }

    @Test
    @DisplayName("Update another user's goal should be blocked")
    void testUpdateOtherUserGoalBlocked() throws Exception {
        MvcResult result = createGoalForUserA("UserA Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        String updateBody = objectMapper.writeValueAsString(Map.of("title", "Hacked"));

        mockMvc.perform(patch("/api/goals/" + goalId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Goal not found or access denied"));
    }

    // ─── PROGRESS ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Update progress to 75% — goal stays IN_PROGRESS")
    void testUpdateProgress75() throws Exception {
        MvcResult result = createGoalForUserA("Progress Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        // Start it first
        mockMvc.perform(post("/api/goals/" + goalId + "/start")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/goals/" + goalId + "/progress")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"progress\": 75}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progress").value(75))
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
    }

    @Test
    @DisplayName("Update progress to 100% — goal auto-completes")
    void testUpdateProgress100AutoCompletes() throws Exception {
        MvcResult result = createGoalForUserA("AutoComplete Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(post("/api/goals/" + goalId + "/start")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/goals/" + goalId + "/progress")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"progress\": 100}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progress").value(100))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty());
    }

    // ─── STATE TRANSITIONS ────────────────────────────────────────────────────

    @Test
    @DisplayName("Start goal: TODO → IN_PROGRESS")
    void testStartGoal() throws Exception {
        MvcResult result = createGoalForUserA("Start Test Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(post("/api/goals/" + goalId + "/start")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
    }

    @Test
    @DisplayName("Complete goal: IN_PROGRESS → COMPLETED with progress=100")
    void testCompleteGoal() throws Exception {
        MvcResult result = createGoalForUserA("Complete Test Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(post("/api/goals/" + goalId + "/start")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/goals/" + goalId + "/complete")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.progress").value(100))
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty());
    }

    @Test
    @DisplayName("Cancel goal: IN_PROGRESS → CANCELLED")
    void testCancelGoal() throws Exception {
        MvcResult result = createGoalForUserA("Cancel Test Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(post("/api/goals/" + goalId + "/start")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/goals/" + goalId + "/cancel")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("Invalid transition: COMPLETED → IN_PROGRESS should return 409")
    void testInvalidStateTransitionCompletedToStart() throws Exception {
        MvcResult result = createGoalForUserA("Invalid Transition Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(post("/api/goals/" + goalId + "/complete")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // Try to start already-completed goal
        mockMvc.perform(post("/api/goals/" + goalId + "/start")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Invalid transition: CANCELLED → COMPLETE should return 409")
    void testInvalidStateTransitionCancelledToComplete() throws Exception {
        MvcResult result = createGoalForUserA("Cancelled Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(post("/api/goals/" + goalId + "/cancel")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/goals/" + goalId + "/complete")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isConflict());
    }

    // ─── DELETE ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Delete own goal")
    void testDeleteOwnGoal() throws Exception {
        MvcResult result = createGoalForUserA("Delete Me");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(delete("/api/goals/" + goalId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Verify it's gone
        mockMvc.perform(get("/api/goals/" + goalId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Delete another user's goal should be blocked")
    void testDeleteOtherUserGoalBlocked() throws Exception {
        MvcResult result = createGoalForUserA("Protected Goal");
        String goalId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(delete("/api/goals/" + goalId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Goal not found or access denied"));
    }

    // ─── Helper ──────────────────────────────────────────────────────────────

    private MvcResult createGoalForUserA(String title) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "title", title,
                "goalType", "PERSONAL",
                "priority", "MEDIUM"
        ));
        return mockMvc.perform(post("/api/goals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
    }
}
