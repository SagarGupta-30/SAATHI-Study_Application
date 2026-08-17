package com.saathi.user.dto;

import com.saathi.common.enums.Role;
import com.saathi.common.enums.UserStatus;
import com.saathi.user.entity.User;
import com.saathi.user.entity.UserPrivacySettings;

import java.time.Instant;
import java.util.UUID;

public class UserProfileResponse {

    private UUID id;
    private String email;
    private String firstName;
    private String lastName;
    private String displayName;
    private String profileImageUrl;
    private String institution;
    private String timezone;
    private UserStatus status;
    private Role role;
    private Instant createdAt;

    private UserPrivacySettingsDto privacySettings;

    public UserProfileResponse() {
    }

    public static UserProfileResponse fromEntity(User user, UserPrivacySettings privacy) {
        if (user == null) return null;
        UserProfileResponse response = new UserProfileResponse();
        response.setId(user.getId());
        response.setEmail(user.getEmail());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setDisplayName(user.getDisplayName());
        response.setProfileImageUrl(user.getProfileImageUrl());
        response.setInstitution(user.getInstitution());
        response.setTimezone(user.getTimezone());
        response.setStatus(user.getStatus());
        response.setRole(user.getRole());
        response.setCreatedAt(user.getCreatedAt());

        if (privacy != null) {
            response.setPrivacySettings(UserPrivacySettingsDto.fromEntity(privacy));
        }
        return response;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public String getInstitution() {
        return institution;
    }

    public void setInstitution(String institution) {
        this.institution = institution;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public UserPrivacySettingsDto getPrivacySettings() {
        return privacySettings;
    }

    public void setPrivacySettings(UserPrivacySettingsDto privacySettings) {
        this.privacySettings = privacySettings;
    }
}
