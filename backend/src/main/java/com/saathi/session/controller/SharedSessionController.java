package com.saathi.session.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.session.service.SharedSessionService;
import com.saathi.session.shared.dto.SharedStudySessionDto;
import com.saathi.session.shared.dto.StudyInvitationRequest;
import com.saathi.user.entity.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/shared-sessions")
public class SharedSessionController {

    private final SharedSessionService sharedSessionService;

    public SharedSessionController(SharedSessionService sharedSessionService) {
        this.sharedSessionService = sharedSessionService;
    }

    @PostMapping("/invite")
    public ResponseEntity<ApiResponse<SharedStudySessionDto>> invitePartner(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody StudyInvitationRequest request) {
        SharedStudySessionDto response = sharedSessionService.invitePartner(user, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Study invitation sent successfully"));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<ApiResponse<SharedStudySessionDto>> acceptInvitation(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        SharedStudySessionDto response = sharedSessionService.acceptInvitation(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Study invitation accepted"));
    }

    @PostMapping("/{id}/decline")
    public ResponseEntity<ApiResponse<SharedStudySessionDto>> declineInvitation(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        SharedStudySessionDto response = sharedSessionService.declineInvitation(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Study invitation declined"));
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<ApiResponse<SharedStudySessionDto>> pauseSession(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        SharedStudySessionDto response = sharedSessionService.pauseSession(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Shared session paused"));
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<ApiResponse<SharedStudySessionDto>> resumeSession(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        SharedStudySessionDto response = sharedSessionService.resumeSession(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Shared session resumed"));
    }

    @PostMapping("/{id}/finish")
    public ResponseEntity<ApiResponse<SharedStudySessionDto>> finishSession(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        SharedStudySessionDto response = sharedSessionService.finishSession(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Shared session finished"));
    }

    @PostMapping("/{id}/leave")
    public ResponseEntity<ApiResponse<SharedStudySessionDto>> leaveSession(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        SharedStudySessionDto response = sharedSessionService.leaveSession(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Left shared session"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SharedStudySessionDto>> getSession(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        SharedStudySessionDto response = sharedSessionService.getSessionById(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Shared session retrieved"));
    }
}
