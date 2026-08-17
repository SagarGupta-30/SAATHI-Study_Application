package com.saathi.schedule.dto;

import com.saathi.common.enums.ActivityType;
import com.saathi.common.enums.ScheduleStatus;
import com.saathi.schedule.entity.DailySchedule;
import com.saathi.subject.dto.SubjectDto;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public class DailyScheduleResponse {

    private UUID id;
    private LocalDate scheduleDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private int plannedDurationMinutes;
    private int actualDurationMinutes;
    private String title;
    private ActivityType activityType;
    private ScheduleStatus status;
    private SubjectDto subject;
    private UUID goalId;
    private String goalTitle;
    private UUID sourceTimetableEntryId;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;

    public DailyScheduleResponse() {
    }

    public static DailyScheduleResponse fromEntity(DailySchedule schedule, int actualDurationMinutes) {
        DailyScheduleResponse dto = new DailyScheduleResponse();
        dto.id = schedule.getId();
        dto.scheduleDate = schedule.getScheduleDate();
        dto.startTime = schedule.getStartTime();
        dto.endTime = schedule.getEndTime();
        dto.plannedDurationMinutes = (int) Duration.between(schedule.getStartTime(), schedule.getEndTime()).toMinutes();
        dto.actualDurationMinutes = actualDurationMinutes;
        dto.title = schedule.getTitle();
        dto.activityType = schedule.getActivityType();
        dto.status = schedule.getStatus();
        dto.subject = schedule.getSubject() != null ? SubjectDto.fromEntity(schedule.getSubject()) : null;
        dto.goalId = schedule.getGoal() != null ? schedule.getGoal().getId() : null;
        dto.goalTitle = schedule.getGoal() != null ? schedule.getGoal().getTitle() : null;
        dto.sourceTimetableEntryId = schedule.getSourceTimetableEntry() != null ? schedule.getSourceTimetableEntry().getId() : null;
        dto.notes = schedule.getNotes();
        dto.createdAt = schedule.getCreatedAt();
        dto.updatedAt = schedule.getUpdatedAt();
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public int getPlannedDurationMinutes() {
        return plannedDurationMinutes;
    }

    public void setPlannedDurationMinutes(int plannedDurationMinutes) {
        this.plannedDurationMinutes = plannedDurationMinutes;
    }

    public int getActualDurationMinutes() {
        return actualDurationMinutes;
    }

    public void setActualDurationMinutes(int actualDurationMinutes) {
        this.actualDurationMinutes = actualDurationMinutes;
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

    public ScheduleStatus getStatus() {
        return status;
    }

    public void setStatus(ScheduleStatus status) {
        this.status = status;
    }

    public SubjectDto getSubject() {
        return subject;
    }

    public void setSubject(SubjectDto subject) {
        this.subject = subject;
    }

    public UUID getGoalId() {
        return goalId;
    }

    public void setGoalId(UUID goalId) {
        this.goalId = goalId;
    }

    public String getGoalTitle() {
        return goalTitle;
    }

    public void setGoalTitle(String goalTitle) {
        this.goalTitle = goalTitle;
    }

    public UUID getSourceTimetableEntryId() {
        return sourceTimetableEntryId;
    }

    public void setSourceTimetableEntryId(UUID sourceTimetableEntryId) {
        this.sourceTimetableEntryId = sourceTimetableEntryId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
