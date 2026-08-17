package com.saathi.partner.dto;

import java.time.Instant;
import java.util.UUID;

public class PartnerStudyStatusResponse {

    private UUID userId;
    private String status; // STUDYING, OFFLINE, PRIVATE
    private String currentSubjectName;
    private Instant activeSince;

    public PartnerStudyStatusResponse() {
    }

    public PartnerStudyStatusResponse(UUID userId, String status, String currentSubjectName, Instant activeSince) {
        this.userId = userId;
        this.status = status;
        this.currentSubjectName = currentSubjectName;
        this.activeSince = activeSince;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCurrentSubjectName() {
        return currentSubjectName;
    }

    public void setCurrentSubjectName(String currentSubjectName) {
        this.currentSubjectName = currentSubjectName;
    }

    public Instant getActiveSince() {
        return activeSince;
    }

    public void setActiveSince(Instant activeSince) {
        this.activeSince = activeSince;
    }
}
