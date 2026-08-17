package com.saathi.user.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.user.dto.UserProfileResponse;
import com.saathi.user.dto.UserProfileUpdateRequest;
import com.saathi.user.dto.UserPrivacySettingsDto;
import com.saathi.user.dto.UserPrivacySettingsUpdateRequest;
import com.saathi.user.entity.User;
import com.saathi.user.service.UserPrivacyService;
import com.saathi.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;
    private final UserPrivacyService userPrivacyService;

    public UserController(UserService userService, UserPrivacyService userPrivacyService) {
        this.userService = userService;
        this.userPrivacyService = userPrivacyService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile(@AuthenticationPrincipal User user) {
        UserProfileResponse profile = userService.getProfile(user);
        return ResponseEntity.ok(ApiResponse.success(profile, "User profile retrieved successfully"));
    }

    @PatchMapping
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UserProfileUpdateRequest request) {
        UserProfileResponse updatedProfile = userService.updateProfile(user, request);
        return ResponseEntity.ok(ApiResponse.success(updatedProfile, "Profile updated successfully"));
    }

    @GetMapping("/privacy")
    public ResponseEntity<ApiResponse<UserPrivacySettingsDto>> getPrivacySettings(@AuthenticationPrincipal User user) {
        UserPrivacySettingsDto privacy = userPrivacyService.getPrivacySettings(user);
        return ResponseEntity.ok(ApiResponse.success(privacy, "Privacy settings retrieved successfully"));
    }

    @PatchMapping("/privacy")
    public ResponseEntity<ApiResponse<UserPrivacySettingsDto>> updatePrivacySettings(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UserPrivacySettingsUpdateRequest request) {
        UserPrivacySettingsDto updatedPrivacy = userPrivacyService.updatePrivacySettings(user, request);
        return ResponseEntity.ok(ApiResponse.success(updatedPrivacy, "Privacy settings updated successfully"));
    }
}
