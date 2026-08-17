package com.saathi.partner.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public class SendPartnerRequest {

    @NotNull(message = "Target user ID is required")
    private UUID userId;

    public SendPartnerRequest() {
    }

    public SendPartnerRequest(UUID userId) {
        this.userId = userId;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }
}
