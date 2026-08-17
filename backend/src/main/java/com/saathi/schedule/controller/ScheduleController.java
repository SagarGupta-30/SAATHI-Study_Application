package com.saathi.schedule.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.schedule.dto.*;
import com.saathi.schedule.service.ScheduleService;
import com.saathi.user.entity.User;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {

    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    // =========================================================================
    // TIMETABLE ENDPOINTS
    // =========================================================================

    @GetMapping("/timetable")
    public ResponseEntity<ApiResponse<List<TimetableEntryResponse>>> getTimetable(
            @AuthenticationPrincipal User user) {
        List<TimetableEntryResponse> entries = scheduleService.getTimetable(user);
        return ResponseEntity.ok(ApiResponse.success(entries, "Timetable retrieved successfully"));
    }

    @PostMapping("/timetable")
    public ResponseEntity<ApiResponse<TimetableEntryResponse>> createTimetableEntry(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody TimetableEntryRequest request) {
        TimetableEntryResponse response = scheduleService.createTimetableEntry(user, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Timetable entry created successfully"));
    }

    @GetMapping("/timetable/{id}")
    public ResponseEntity<ApiResponse<TimetableEntryResponse>> getTimetableEntryById(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        TimetableEntryResponse response = scheduleService.getTimetableEntryById(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Timetable entry retrieved successfully"));
    }

    @PatchMapping("/timetable/{id}")
    public ResponseEntity<ApiResponse<TimetableEntryResponse>> updateTimetableEntry(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody TimetableEntryRequest request) {
        TimetableEntryResponse response = scheduleService.updateTimetableEntry(user, id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Timetable entry updated successfully"));
    }

    @DeleteMapping("/timetable/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTimetableEntry(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        scheduleService.deleteTimetableEntry(user, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Timetable entry deleted successfully"));
    }

    @PatchMapping("/timetable/{id}/toggle")
    public ResponseEntity<ApiResponse<TimetableEntryResponse>> toggleTimetableEntry(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        TimetableEntryResponse response = scheduleService.toggleTimetableEntry(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Timetable entry status toggled successfully"));
    }

    // =========================================================================
    // DAILY SCHEDULE ENDPOINTS
    // =========================================================================

    @GetMapping("/daily")
    public ResponseEntity<ApiResponse<DailyScheduleWithMetricsResponse>> getDailySchedule(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        DailyScheduleWithMetricsResponse response = scheduleService.getDailyScheduleForDate(user, targetDate);
        return ResponseEntity.ok(ApiResponse.success(response, "Daily schedule retrieved successfully"));
    }

    @PostMapping("/daily")
    public ResponseEntity<ApiResponse<DailyScheduleResponse>> createDailySchedule(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody DailyScheduleRequest request) {
        DailyScheduleResponse response = scheduleService.createDailySchedule(user, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Daily schedule entry created successfully"));
    }

    @GetMapping("/daily/{id}")
    public ResponseEntity<ApiResponse<DailyScheduleResponse>> getDailyScheduleById(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        DailyScheduleResponse response = scheduleService.getDailyScheduleById(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Daily schedule entry retrieved successfully"));
    }

    @PatchMapping("/daily/{id}")
    public ResponseEntity<ApiResponse<DailyScheduleResponse>> updateDailySchedule(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            @Valid @RequestBody DailyScheduleRequest request) {
        DailyScheduleResponse response = scheduleService.updateDailySchedule(user, id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Daily schedule entry updated successfully"));
    }

    @DeleteMapping("/daily/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDailySchedule(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        scheduleService.deleteDailySchedule(user, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Daily schedule entry deleted successfully"));
    }

    @PostMapping("/daily/{id}/start")
    public ResponseEntity<ApiResponse<DailyScheduleResponse>> startDailySchedule(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        DailyScheduleResponse response = scheduleService.startDailySchedule(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Daily schedule entry started"));
    }

    @PostMapping("/daily/{id}/complete")
    public ResponseEntity<ApiResponse<DailyScheduleResponse>> completeDailySchedule(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        DailyScheduleResponse response = scheduleService.completeDailySchedule(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Daily schedule entry completed"));
    }

    @PostMapping("/daily/{id}/skip")
    public ResponseEntity<ApiResponse<DailyScheduleResponse>> skipDailySchedule(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        DailyScheduleResponse response = scheduleService.skipDailySchedule(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Daily schedule entry skipped"));
    }

    @PostMapping("/daily/{id}/cancel")
    public ResponseEntity<ApiResponse<DailyScheduleResponse>> cancelDailySchedule(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        DailyScheduleResponse response = scheduleService.cancelDailySchedule(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Daily schedule entry cancelled"));
    }

    @GetMapping("/daily/summary")
    public ResponseEntity<ApiResponse<DailyScheduleSummaryResponse>> getDailySummary(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        DailyScheduleSummaryResponse summary = scheduleService.getDailySummary(user, targetDate);
        return ResponseEntity.ok(ApiResponse.success(summary, "Daily schedule summary retrieved successfully"));
    }
}
