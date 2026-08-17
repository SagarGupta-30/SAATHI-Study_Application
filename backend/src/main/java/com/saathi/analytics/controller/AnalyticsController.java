package com.saathi.analytics.controller;

import com.saathi.analytics.dto.*;
import com.saathi.analytics.service.AnalyticsService;
import com.saathi.analytics.service.StudyStreakService;
import com.saathi.common.dto.ApiResponse;
import com.saathi.user.entity.User;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final StudyStreakService streakService;

    public AnalyticsController(AnalyticsService analyticsService, StudyStreakService streakService) {
        this.analyticsService = analyticsService;
        this.streakService = streakService;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<AnalyticsOverviewResponse>> getOverview(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "range", defaultValue = "7D") String range) {
        AnalyticsTimeRange timeRange = AnalyticsTimeRange.fromString(range);
        AnalyticsOverviewResponse response = analyticsService.getOverview(user, timeRange);
        return ResponseEntity.ok(ApiResponse.success(response, "Analytics overview retrieved"));
    }

    @GetMapping("/study-trend")
    public ResponseEntity<ApiResponse<StudyTrendResponse>> getStudyTrend(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "range", defaultValue = "7D") String range) {
        AnalyticsTimeRange timeRange = AnalyticsTimeRange.fromString(range);
        StudyTrendResponse response = analyticsService.getStudyTrend(user, timeRange);
        return ResponseEntity.ok(ApiResponse.success(response, "Study trend retrieved"));
    }

    @GetMapping("/subjects")
    public ResponseEntity<ApiResponse<SubjectAnalyticsResponse>> getSubjectAnalytics(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "range", defaultValue = "30D") String range) {
        AnalyticsTimeRange timeRange = AnalyticsTimeRange.fromString(range);
        SubjectAnalyticsResponse response = analyticsService.getSubjectAnalytics(user, timeRange);
        return ResponseEntity.ok(ApiResponse.success(response, "Subject analytics retrieved"));
    }

    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<StudySessionAnalyticsResponse>> getSessionAnalytics(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "range", defaultValue = "30D") String range) {
        AnalyticsTimeRange timeRange = AnalyticsTimeRange.fromString(range);
        StudySessionAnalyticsResponse response = analyticsService.getSessionAnalytics(user, timeRange);
        return ResponseEntity.ok(ApiResponse.success(response, "Session analytics retrieved"));
    }

    @GetMapping("/goals")
    public ResponseEntity<ApiResponse<GoalAnalyticsResponse>> getGoalAnalytics(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "range", defaultValue = "30D") String range) {
        AnalyticsTimeRange timeRange = AnalyticsTimeRange.fromString(range);
        GoalAnalyticsResponse response = analyticsService.getGoalAnalytics(user, timeRange);
        return ResponseEntity.ok(ApiResponse.success(response, "Goal analytics retrieved"));
    }

    @GetMapping("/schedule")
    public ResponseEntity<ApiResponse<ScheduleAnalyticsResponse>> getScheduleAnalytics(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "range", defaultValue = "7D") String range) {
        AnalyticsTimeRange timeRange = AnalyticsTimeRange.fromString(range);
        ScheduleAnalyticsResponse response = analyticsService.getScheduleAnalytics(user, timeRange);
        return ResponseEntity.ok(ApiResponse.success(response, "Schedule analytics retrieved"));
    }

    @GetMapping("/streak")
    public ResponseEntity<ApiResponse<StreakResponse>> getStreak(@AuthenticationPrincipal User user) {
        StreakResponse response = streakService.getStreak(user);
        return ResponseEntity.ok(ApiResponse.success(response, "Study streak retrieved"));
    }

    @GetMapping("/insights")
    public ResponseEntity<ApiResponse<InsightResponse>> getInsights(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "range", defaultValue = "30D") String range) {
        AnalyticsTimeRange timeRange = AnalyticsTimeRange.fromString(range);
        InsightResponse response = analyticsService.getInsights(user, timeRange);
        return ResponseEntity.ok(ApiResponse.success(response, "Insights retrieved"));
    }

    @GetMapping("/partner/{partnerId}")
    public ResponseEntity<ApiResponse<PartnerAnalyticsResponse>> getPartnerAnalytics(
            @AuthenticationPrincipal User user,
            @PathVariable UUID partnerId,
            @RequestParam(name = "range", defaultValue = "30D") String range) {
        AnalyticsTimeRange timeRange = AnalyticsTimeRange.fromString(range);
        PartnerAnalyticsResponse response = analyticsService.getPartnerAnalytics(user, partnerId, timeRange);
        return ResponseEntity.ok(ApiResponse.success(response, "Partner analytics retrieved"));
    }
}
