package com.saathi.partner.dto;

import java.util.UUID;

public class UserSearchResponse {

    private UUID id;
    private String displayName;
    private String firstName;
    private String lastName;
    private String institution;
    private String profileImageUrl;
    private String relationshipStatus; // NONE, REQUEST_SENT, REQUEST_RECEIVED, CONNECTED
    private UUID requestId;

    public UserSearchResponse() {
    }

    public UserSearchResponse(UUID id, String displayName, String firstName, String lastName, String institution, String profileImageUrl, String relationshipStatus, UUID requestId) {
        this.id = id;
        this.displayName = displayName;
        this.firstName = firstName;
        this.lastName = lastName;
        this.institution = institution;
        this.profileImageUrl = profileImageUrl;
        this.relationshipStatus = relationshipStatus;
        this.requestId = requestId;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public String getRelationshipStatus() {
        return relationshipStatus;
    }

    public void setRelationshipStatus(String relationshipStatus) {
        this.relationshipStatus = relationshipStatus;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public void setRequestId(UUID requestId) {
        this.requestId = requestId;
    }
}
