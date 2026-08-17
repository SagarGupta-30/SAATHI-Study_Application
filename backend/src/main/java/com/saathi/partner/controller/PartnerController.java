package com.saathi.partner.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.partner.dto.*;
import com.saathi.partner.service.PartnerService;
import com.saathi.schedule.dto.DailyScheduleResponse;
import com.saathi.schedule.dto.DailyScheduleSummaryResponse;
import com.saathi.user.entity.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/partners")
public class PartnerController {

    private final PartnerService partnerService;

    public PartnerController(PartnerService partnerService) {
        this.partnerService = partnerService;
    }

    // =========================================================================
    // 1. USER SEARCH
    // =========================================================================

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<UserSearchResponse>>> searchUsers(
            @AuthenticationPrincipal User user,
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 50));
        Page<UserSearchResponse> results = partnerService.searchUsers(user, q, pageable);
        return ResponseEntity.ok(ApiResponse.success(results, "User search completed"));
    }

    // =========================================================================
    // 2. PARTNER REQUESTS
    // =========================================================================

    @PostMapping("/requests")
    public ResponseEntity<ApiResponse<PartnerRequestResponse>> sendRequest(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody SendPartnerRequest request) {
        PartnerRequestResponse response = partnerService.sendRequest(user, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Partner request sent successfully"));
    }

    @GetMapping("/requests/incoming")
    public ResponseEntity<ApiResponse<List<PartnerRequestResponse>>> getIncomingRequests(
            @AuthenticationPrincipal User user) {
        List<PartnerRequestResponse> incoming = partnerService.getIncomingRequests(user);
        return ResponseEntity.ok(ApiResponse.success(incoming, "Incoming partner requests retrieved"));
    }

    @GetMapping("/requests/outgoing")
    public ResponseEntity<ApiResponse<List<PartnerRequestResponse>>> getOutgoingRequests(
            @AuthenticationPrincipal User user) {
        List<PartnerRequestResponse> outgoing = partnerService.getOutgoingRequests(user);
        return ResponseEntity.ok(ApiResponse.success(outgoing, "Outgoing partner requests retrieved"));
    }

    @PostMapping("/requests/{id}/accept")
    public ResponseEntity<ApiResponse<PartnerSummaryResponse>> acceptRequest(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        PartnerSummaryResponse response = partnerService.acceptRequest(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Partner request accepted"));
    }

    @PostMapping("/requests/{id}/reject")
    public ResponseEntity<ApiResponse<PartnerRequestResponse>> rejectRequest(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        PartnerRequestResponse response = partnerService.rejectRequest(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Partner request rejected"));
    }

    @PostMapping("/requests/{id}/cancel")
    public ResponseEntity<ApiResponse<PartnerRequestResponse>> cancelRequest(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        PartnerRequestResponse response = partnerService.cancelRequest(user, id);
        return ResponseEntity.ok(ApiResponse.success(response, "Partner request cancelled"));
    }

    // =========================================================================
    // 3. PARTNERS LIST & DETAIL
    // =========================================================================

    @GetMapping
    public ResponseEntity<ApiResponse<List<PartnerSummaryResponse>>> getPartners(
            @AuthenticationPrincipal User user) {
        List<PartnerSummaryResponse> partners = partnerService.getPartners(user);
        return ResponseEntity.ok(ApiResponse.success(partners, "Active study partners retrieved"));
    }

    @DeleteMapping("/{partnerId}")
    public ResponseEntity<ApiResponse<Void>> removePartner(
            @AuthenticationPrincipal User user,
            @PathVariable UUID partnerId) {
        partnerService.removePartner(user, partnerId);
        return ResponseEntity.ok(ApiResponse.success(null, "Study partner removed successfully"));
    }

    @GetMapping("/{partnerId}")
    public ResponseEntity<ApiResponse<PartnerDetailResponse>> getPartnerDetail(
            @AuthenticationPrincipal User user,
            @PathVariable UUID partnerId) {
        PartnerDetailResponse detail = partnerService.getPartnerDetail(user, partnerId);
        return ResponseEntity.ok(ApiResponse.success(detail, "Partner details retrieved"));
    }

    // =========================================================================
    // 4. PRIVACY-AWARE PARTNER DATA ACCESS
    // =========================================================================

    @GetMapping("/{partnerId}/schedule")
    public ResponseEntity<ApiResponse<List<DailyScheduleResponse>>> getPartnerSchedule(
            @AuthenticationPrincipal User user,
            @PathVariable UUID partnerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<DailyScheduleResponse> schedule = partnerService.getPartnerSchedule(user, partnerId, date);
        return ResponseEntity.ok(ApiResponse.success(schedule, "Partner schedule retrieved"));
    }

    @GetMapping("/{partnerId}/stats/today")
    public ResponseEntity<ApiResponse<DailyScheduleSummaryResponse>> getPartnerTodayStats(
            @AuthenticationPrincipal User user,
            @PathVariable UUID partnerId) {
        DailyScheduleSummaryResponse stats = partnerService.getPartnerTodayStats(user, partnerId);
        return ResponseEntity.ok(ApiResponse.success(stats, "Partner today stats retrieved"));
    }

    @GetMapping("/{partnerId}/study-status")
    public ResponseEntity<ApiResponse<PartnerStudyStatusResponse>> getPartnerStudyStatus(
            @AuthenticationPrincipal User user,
            @PathVariable UUID partnerId) {
        PartnerStudyStatusResponse status = partnerService.getPartnerStudyStatus(user, partnerId);
        return ResponseEntity.ok(ApiResponse.success(status, "Partner study status retrieved"));
    }
}
