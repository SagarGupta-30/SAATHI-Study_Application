package com.saathi.reminder.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.reminder.dto.ReminderPreferencesDto;
import com.saathi.reminder.dto.ReminderPreferencesUpdateRequest;
import com.saathi.reminder.service.ReminderService;
import com.saathi.user.entity.User;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reminders/preferences")
public class ReminderPreferencesController {

    private final ReminderService reminderService;

    public ReminderPreferencesController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ReminderPreferencesDto>> getPreferences(@AuthenticationPrincipal User user) {
        ReminderPreferencesDto dto = reminderService.getPreferencesDto(user);
        return ResponseEntity.ok(ApiResponse.success(dto, "Reminder preferences retrieved successfully"));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<ReminderPreferencesDto>> updatePreferences(
            @AuthenticationPrincipal User user,
            @RequestBody ReminderPreferencesUpdateRequest request) {
        ReminderPreferencesDto dto = reminderService.updatePreferences(user, request);
        return ResponseEntity.ok(ApiResponse.success(dto, "Reminder preferences updated successfully"));
    }
}
