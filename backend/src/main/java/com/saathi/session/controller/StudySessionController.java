package com.saathi.session.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.common.enums.SessionStatus;
import com.saathi.session.dto.StartSessionRequest;
import com.saathi.session.dto.StudySessionResponse;
import com.saathi.session.dto.TodayFocusSummaryResponse;
import com.saathi.session.service.StudySessionService;
import com.saathi.user.entity.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/study/sessions")
public class StudySessionController {

    private final StudySessionService studySessionService;

    public StudySessionController(StudySessionService studySessionService) {
        this.studySessionService = studySessionService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<StudySessionResponse>> startSession(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody StartSessionRequest request) {
        StudySessionResponse sessionResponse = studySessionService.startSession(user, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(sessionResponse, "Study session started successfully"));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<StudySessionResponse>> getActiveSession(@AuthenticationPrincipal User user) {
        StudySessionResponse activeSession = studySessionService.getActiveSession(user).orElse(null);
        return ResponseEntity.ok(ApiResponse.success(activeSession, "Active study session query completed"));
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<TodayFocusSummaryResponse>> getTodaySummary(@AuthenticationPrincipal User user) {
        TodayFocusSummaryResponse summary = studySessionService.getTodayFocusSummary(user);
        return ResponseEntity.ok(ApiResponse.success(summary, "Today focus summary retrieved successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<StudySessionResponse>>> getSessionHistory(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "subjectId", required = false) UUID subjectId,
            @RequestParam(name = "status", required = false) SessionStatus status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<StudySessionResponse> history = studySessionService.getSessionHistory(user, subjectId, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(history, "Session history retrieved successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<StudySessionResponse>> getSessionById(
            @AuthenticationPrincipal User user,
            @PathVariable("id") UUID sessionId) {
        StudySessionResponse sessionResponse = studySessionService.getSessionById(user, sessionId);
        return ResponseEntity.ok(ApiResponse.success(sessionResponse, "Study session retrieved successfully"));
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<ApiResponse<StudySessionResponse>> pauseSession(
            @AuthenticationPrincipal User user,
            @PathVariable("id") UUID sessionId) {
        StudySessionResponse sessionResponse = studySessionService.pauseSession(user, sessionId);
        return ResponseEntity.ok(ApiResponse.success(sessionResponse, "Study session paused successfully"));
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<ApiResponse<StudySessionResponse>> resumeSession(
            @AuthenticationPrincipal User user,
            @PathVariable("id") UUID sessionId) {
        StudySessionResponse sessionResponse = studySessionService.resumeSession(user, sessionId);
        return ResponseEntity.ok(ApiResponse.success(sessionResponse, "Study session resumed successfully"));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<StudySessionResponse>> completeSession(
            @AuthenticationPrincipal User user,
            @PathVariable("id") UUID sessionId) {
        StudySessionResponse sessionResponse = studySessionService.completeSession(user, sessionId);
        return ResponseEntity.ok(ApiResponse.success(sessionResponse, "Study session completed successfully"));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<StudySessionResponse>> cancelSession(
            @AuthenticationPrincipal User user,
            @PathVariable("id") UUID sessionId) {
        StudySessionResponse sessionResponse = studySessionService.cancelSession(user, sessionId);
        return ResponseEntity.ok(ApiResponse.success(sessionResponse, "Study session cancelled successfully"));
    }
}
