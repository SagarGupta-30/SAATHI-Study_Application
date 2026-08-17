package com.saathi.partner.dto;

import com.saathi.common.enums.PartnerStatus;
import com.saathi.partner.entity.PartnerConnection;
import com.saathi.user.entity.User;

import java.time.Instant;
import java.util.UUID;

public class PartnerSummaryResponse {

    private UUID userId;
    private String displayName;
    private String firstName;
    private String lastName;
    private String institution;
    private String profileImageUrl;
    private Instant establishedAt;
    private PartnerStatus status;

    public PartnerSummaryResponse() {
    }

    public static PartnerSummaryResponse fromEntity(PartnerConnection conn) {
        PartnerSummaryResponse dto = new PartnerSummaryResponse();
        User partnerUser = conn.getPartner();
        if (partnerUser != null) {
            dto.userId = partnerUser.getId();
            dto.displayName = partnerUser.getDisplayName();
            dto.firstName = partnerUser.getFirstName();
            dto.lastName = partnerUser.getLastName();
            dto.institution = partnerUser.getInstitution();
            dto.profileImageUrl = partnerUser.getProfileImageUrl();
        }
        dto.establishedAt = conn.getEstablishedAt();
        dto.status = conn.getStatus();
        return dto;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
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

    public String getInstitution() {
        return institution;
    }

    public void setInstitution(String institution) {
        this.institution = institution;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public Instant getEstablishedAt() {
        return establishedAt;
    }

    public void setEstablishedAt(Instant establishedAt) {
        this.establishedAt = establishedAt;
    }

    public PartnerStatus getStatus() {
        return status;
    }

    public void setStatus(PartnerStatus status) {
        this.status = status;
    }
}
