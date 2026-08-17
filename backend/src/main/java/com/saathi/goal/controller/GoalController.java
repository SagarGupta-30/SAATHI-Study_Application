package com.saathi.goal.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.common.enums.GoalPriority;
import com.saathi.common.enums.GoalStatus;
import com.saathi.common.enums.GoalType;
import com.saathi.goal.dto.*;
import com.saathi.goal.service.GoalService;
import com.saathi.user.entity.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    // ─── POST /api/goals — Create ──────────────────────────────────────────────
    @PostMapping
    public ResponseEntity<ApiResponse<GoalResponse>> createGoal(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateGoalRequest request) {
        GoalResponse goal = goalService.createGoal(user, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(goal, "Goal created successfully"));
    }

    // ─── GET /api/goals — List with filters ───────────────────────────────────
    @GetMapping
    public ResponseEntity<ApiResponse<Page<GoalResponse>>> listGoals(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) GoalStatus status,
            @RequestParam(required = false) GoalType goalType,
            @RequestParam(required = false) GoalPriority priority,
            @RequestParam(required = false) UUID subjectId,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<GoalResponse> goals = goalService.listGoals(
                user, status, goalType, priority, subjectId, fromDate, toDate, pageable);
        return ResponseEntity.ok(ApiResponse.success(goals, "Goals retrieved successfully"));
    }

    // ─── GET /api/goals/today — Today's goals for dashboard ───────────────────
    @GetMapping("/today")
    public ResponseEntity<ApiResponse<TodayGoalsSummaryResponse>> getTodayGoals(
            @AuthenticationPrincipal User user) {
        TodayGoalsSummaryResponse summary = goalService.getTodayGoals(user);
        return ResponseEntity.ok(ApiResponse.success(summary, "Today's goals retrieved successfully"));
    }

    // ─── GET /api/goals/active — Active goals list (for focus form) ───────────
    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<GoalResponse>>> getActiveGoals(
            @AuthenticationPrincipal User user) {
        List<GoalResponse> goals = goalService.getActiveGoalsForUser(user);
        return ResponseEntity.ok(ApiResponse.success(goals, "Active goals retrieved successfully"));
    }

    // ─── GET /api/goals/{id} — Single goal ────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<GoalResponse>> getGoalById(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        GoalResponse goal = goalService.getGoalById(user, id);
        return ResponseEntity.ok(ApiResponse.success(goal, "Goal retrieved successfully"));
    }

    // ─── PATCH /api/goals/{id} — Update editable fields ──────────────────────
    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<GoalResponse>> updateGoal(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateGoalRequest request) {
        GoalResponse goal = goalService.updateGoal(user, id, request);
        return ResponseEntity.ok(ApiResponse.success(goal, "Goal updated successfully"));
    }

    // ─── PATCH /api/goals/{id}/progress — Update progress ────────────────────
    @PatchMapping("/{id}/progress")
    public ResponseEntity<ApiResponse<GoalResponse>> updateGoalProgress(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateGoalProgressRequest request) {
        GoalResponse goal = goalService.updateGoalProgress(user, id, request.getProgress());
        return ResponseEntity.ok(ApiResponse.success(goal, "Goal progress updated successfully"));
    }

    // ─── POST /api/goals/{id}/start — TODO → IN_PROGRESS ─────────────────────
    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<GoalResponse>> startGoal(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        GoalResponse goal = goalService.startGoal(user, id);
        return ResponseEntity.ok(ApiResponse.success(goal, "Goal started successfully"));
    }

    // ─── POST /api/goals/{id}/complete — → COMPLETED ──────────────────────────
    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<GoalResponse>> completeGoal(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        GoalResponse goal = goalService.completeGoal(user, id);
        return ResponseEntity.ok(ApiResponse.success(goal, "Goal completed successfully"));
    }

    // ─── POST /api/goals/{id}/cancel — → CANCELLED ────────────────────────────
    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<GoalResponse>> cancelGoal(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        GoalResponse goal = goalService.cancelGoal(user, id);
        return ResponseEntity.ok(ApiResponse.success(goal, "Goal cancelled successfully"));
    }

    // ─── DELETE /api/goals/{id} ────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteGoal(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        goalService.deleteGoal(user, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Goal deleted successfully"));
    }
}
