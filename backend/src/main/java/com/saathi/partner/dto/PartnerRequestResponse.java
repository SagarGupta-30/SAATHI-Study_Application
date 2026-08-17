package com.saathi.partner.dto;

import com.saathi.common.enums.RequestStatus;
import com.saathi.partner.entity.PartnerRequest;

import java.time.Instant;
import java.util.UUID;

public class PartnerRequestResponse {

    private UUID id;
    private UUID senderId;
    private String senderDisplayName;
    private String senderFirstName;
    private String senderLastName;
    private String senderInstitution;
    private UUID receiverId;
    private String receiverDisplayName;
    private String receiverFirstName;
    private String receiverLastName;
    private String receiverInstitution;
    private RequestStatus status;
    private Instant createdAt;

    public PartnerRequestResponse() {
    }

    public static PartnerRequestResponse fromEntity(PartnerRequest req) {
        PartnerRequestResponse dto = new PartnerRequestResponse();
        dto.id = req.getId();
        if (req.getSender() != null) {
            dto.senderId = req.getSender().getId();
            dto.senderDisplayName = req.getSender().getDisplayName();
            dto.senderFirstName = req.getSender().getFirstName();
            dto.senderLastName = req.getSender().getLastName();
            dto.senderInstitution = req.getSender().getInstitution();
        }
        if (req.getReceiver() != null) {
            dto.receiverId = req.getReceiver().getId();
            dto.receiverDisplayName = req.getReceiver().getDisplayName();
            dto.receiverFirstName = req.getReceiver().getFirstName();
            dto.receiverLastName = req.getReceiver().getLastName();
            dto.receiverInstitution = req.getReceiver().getInstitution();
        }
        dto.status = req.getStatus();
        dto.createdAt = req.getCreatedAt();
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getSenderId() {
        return senderId;
    }

    public void setSenderId(UUID senderId) {
        this.senderId = senderId;
    }

    public String getSenderDisplayName() {
        return senderDisplayName;
    }

    public void setSenderDisplayName(String senderDisplayName) {
        this.senderDisplayName = senderDisplayName;
    }

    public String getSenderFirstName() {
        return senderFirstName;
    }

    public void setSenderFirstName(String senderFirstName) {
        this.senderFirstName = senderFirstName;
    }

    public String getSenderLastName() {
        return senderLastName;
    }

    public void setSenderLastName(String senderLastName) {
        this.senderLastName = senderLastName;
    }

    public String getSenderInstitution() {
        return senderInstitution;
    }

    public void setSenderInstitution(String senderInstitution) {
        this.senderInstitution = senderInstitution;
    }

    public UUID getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(UUID receiverId) {
        this.receiverId = receiverId;
    }

    public String getReceiverDisplayName() {
        return receiverDisplayName;
    }

    public void setReceiverDisplayName(String receiverDisplayName) {
        this.receiverDisplayName = receiverDisplayName;
    }

    public String getReceiverFirstName() {
        return receiverFirstName;
    }

    public void setReceiverFirstName(String receiverFirstName) {
        this.receiverFirstName = receiverFirstName;
    }

    public String getReceiverLastName() {
        return receiverLastName;
    }

    public void setReceiverLastName(String receiverLastName) {
        this.receiverLastName = receiverLastName;
    }

    public String getReceiverInstitution() {
        return receiverInstitution;
    }

    public void setReceiverInstitution(String receiverInstitution) {
        this.receiverInstitution = receiverInstitution;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
