package com.saathi.planning.dto;

import java.time.LocalTime;
import java.util.UUID;

public class NextActivityDto {

    private String type;
    private String title;
    private String subjectName;
    private String subjectColor;
    private LocalTime startTime;
    private LocalTime endTime;
    private int durationMinutes;
    private UUID entityId;
    private String actionType;
    private String reason;

    public NextActivityDto() {
    }

    public NextActivityDto(String type, String title, String subjectName, String subjectColor, LocalTime startTime, LocalTime endTime, int durationMinutes, UUID entityId, String actionType, String reason) {
        this.type = type;
        this.title = title;
        this.subjectName = subjectName;
        this.subjectColor = subjectColor;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.entityId = entityId;
        this.actionType = actionType;
        this.reason = reason;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public String getSubjectColor() {
        return subjectColor;
    }

    public void setSubjectColor(String subjectColor) {
        this.subjectColor = subjectColor;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public void setEntityId(UUID entityId) {
        this.entityId = entityId;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
