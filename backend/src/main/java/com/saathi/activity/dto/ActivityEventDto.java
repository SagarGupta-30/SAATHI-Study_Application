package com.saathi.activity.dto;

import com.saathi.activity.entity.ActivityEvent;
import com.saathi.common.enums.ActivityEventType;

import java.time.Instant;
import java.util.UUID;

public class ActivityEventDto {

    private UUID id;
    private UUID userId;
    private UUID actorId;
    private String actorDisplayName;
    private ActivityEventType eventType;
    private String description;
    private String entityType;
    private UUID entityId;
    private String metadata;
    private Instant createdAt;

    public ActivityEventDto() {
    }

    public static ActivityEventDto fromEntity(ActivityEvent e) {
        if (e == null) return null;
        ActivityEventDto dto = new ActivityEventDto();
        dto.setId(e.getId());
        dto.setUserId(e.getUser().getId());
        if (e.getActor() != null) {
            dto.setActorId(e.getActor().getId());
            dto.setActorDisplayName(e.getActor().getDisplayName());
        }
        dto.setEventType(e.getEventType());
        dto.setDescription(e.getDescription());
        dto.setEntityType(e.getEntityType());
        dto.setEntityId(e.getEntityId());
        dto.setMetadata(e.getMetadata());
        dto.setCreatedAt(e.getCreatedAt());
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public UUID getActorId() {
        return actorId;
    }

    public void setActorId(UUID actorId) {
        this.actorId = actorId;
    }

    public String getActorDisplayName() {
        return actorDisplayName;
    }

    public void setActorDisplayName(String actorDisplayName) {
        this.actorDisplayName = actorDisplayName;
    }

    public ActivityEventType getEventType() {
        return eventType;
    }

    public void setEventType(ActivityEventType eventType) {
        this.eventType = eventType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public void setEntityId(UUID entityId) {
        this.entityId = entityId;
    }

    public String getMetadata() {
        return metadata;
    }

    public void setMetadata(String metadata) {
        this.metadata = metadata;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
