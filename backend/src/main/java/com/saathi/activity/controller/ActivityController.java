package com.saathi.activity.controller;

import com.saathi.activity.dto.ActivityEventDto;
import com.saathi.activity.service.ActivityService;
import com.saathi.common.dto.ApiResponse;
import com.saathi.common.enums.ActivityEventType;
import com.saathi.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ActivityEventDto>>> getUserActivity(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "type", required = false) ActivityEventType type,
            @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<ActivityEventDto> activityPage = activityService.getUserActivity(
                user, type, startDate, endDate, PageRequest.of(page, safeSize));
        return ResponseEntity.ok(ApiResponse.success(activityPage, "Activity feed retrieved successfully"));
    }

    @GetMapping("/recent")
    public ResponseEntity<ApiResponse<List<ActivityEventDto>>> getRecentActivities(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "limit", defaultValue = "5") int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 10);
        List<ActivityEventDto> recent = activityService.getRecentActivities(user, safeLimit);
        return ResponseEntity.ok(ApiResponse.success(recent, "Recent activities retrieved successfully"));
    }

    @GetMapping("/partner/{partnerId}")
    public ResponseEntity<ApiResponse<Page<ActivityEventDto>>> getPartnerActivity(
            @AuthenticationPrincipal User user,
            @PathVariable UUID partnerId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<ActivityEventDto> partnerActivity = activityService.getPartnerActivity(
                user, partnerId, PageRequest.of(page, safeSize));
        return ResponseEntity.ok(ApiResponse.success(partnerActivity, "Partner activity retrieved successfully"));
    }
}
