package com.saathi.presence.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.presence.dto.UserPresenceDto;
import com.saathi.presence.service.PresenceService;
import com.saathi.user.entity.User;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/presence")
public class PresenceController {

    private final PresenceService presenceService;

    public PresenceController(PresenceService presenceService) {
        this.presenceService = presenceService;
    }

    @PostMapping("/heartbeat")
    public ResponseEntity<ApiResponse<Void>> heartbeat(@AuthenticationPrincipal User user) {
        presenceService.refreshHeartbeat(user);
        return ResponseEntity.ok(ApiResponse.success(null, "Heartbeat refreshed"));
    }

    @GetMapping("/partners")
    public ResponseEntity<ApiResponse<List<UserPresenceDto>>> getPartnersPresence(@AuthenticationPrincipal User user) {
        List<UserPresenceDto> list = presenceService.getPartnersPresence(user);
        return ResponseEntity.ok(ApiResponse.success(list, "Partners presence retrieved"));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<UserPresenceDto>> getPresence(
            @AuthenticationPrincipal User user,
            @PathVariable UUID userId) {
        UserPresenceDto presence = presenceService.getPresenceForViewer(userId, user);
        return ResponseEntity.ok(ApiResponse.success(presence, "User presence retrieved"));
    }
}
