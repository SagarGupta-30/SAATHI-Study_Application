package com.saathi.schedule.dto;

import com.saathi.common.enums.ActivityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public class DailyScheduleRequest {

    @NotNull(message = "Schedule date is required")
    private LocalDate scheduleDate;

    @NotNull(message = "Start time is required")
    private LocalTime startTime;

    @NotNull(message = "End time is required")
    private LocalTime endTime;

    @NotBlank(message = "Title is required")
    @Size(min = 1, max = 150, message = "Title must be between 1 and 150 characters")
    private String title;

    @NotNull(message = "Activity type is required")
    private ActivityType activityType = ActivityType.STUDY;

    private UUID subjectId;
    private UUID goalId;
    private String notes;

    public DailyScheduleRequest() {
    }

    public DailyScheduleRequest(LocalDate scheduleDate, LocalTime startTime, LocalTime endTime, String title, ActivityType activityType) {
        this.scheduleDate = scheduleDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.title = title;
        this.activityType = activityType != null ? activityType : ActivityType.STUDY;
    }

    public DailyScheduleRequest(LocalDate scheduleDate, LocalTime startTime, LocalTime endTime, String title, ActivityType activityType, UUID subjectId, UUID goalId, String notes) {
        this.scheduleDate = scheduleDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.title = title;
        this.activityType = activityType != null ? activityType : ActivityType.STUDY;
        this.subjectId = subjectId;
        this.goalId = goalId;
        this.notes = notes;
    }

    public LocalDate getScheduleDate() {
        return scheduleDate;
    }

    public void setScheduleDate(LocalDate scheduleDate) {
        this.scheduleDate = scheduleDate;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public ActivityType getActivityType() {
        return activityType;
    }

    public void setActivityType(ActivityType activityType) {
        this.activityType = activityType;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(UUID subjectId) {
        this.subjectId = subjectId;
    }

    public UUID getGoalId() {
        return goalId;
    }

    public void setGoalId(UUID goalId) {
        this.goalId = goalId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
