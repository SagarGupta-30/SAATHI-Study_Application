package com.saathi.planning.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.planning.dto.DailyBriefingResponse;
import com.saathi.planning.dto.RescheduleDailyRequest;
import com.saathi.planning.dto.TodayPlanResponse;
import com.saathi.planning.service.DailyPlanningService;
import com.saathi.schedule.dto.DailyScheduleResponse;
import com.saathi.user.entity.User;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/planning")
public class DailyPlanningController {

    private final DailyPlanningService dailyPlanningService;

    public DailyPlanningController(DailyPlanningService dailyPlanningService) {
        this.dailyPlanningService = dailyPlanningService;
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<TodayPlanResponse>> getTodayPlan(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        TodayPlanResponse response = dailyPlanningService.getTodayPlan(user, date);
        return ResponseEntity.ok(ApiResponse.success(response, "Today plan retrieved successfully"));
    }

    @GetMapping("/today/summary")
    public ResponseEntity<ApiResponse<DailyBriefingResponse>> getTodaySummary(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        DailyBriefingResponse response = dailyPlanningService.getTodaySummary(user, date);
        return ResponseEntity.ok(ApiResponse.success(response, "Today summary briefing retrieved successfully"));
    }

    @PostMapping("/reschedule/{id}")
    public ResponseEntity<ApiResponse<DailyScheduleResponse>> rescheduleDailySchedule(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody RescheduleDailyRequest request) {
        DailyScheduleResponse response = dailyPlanningService.rescheduleDailySchedule(user, id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Daily schedule entry rescheduled successfully"));
    }
}
