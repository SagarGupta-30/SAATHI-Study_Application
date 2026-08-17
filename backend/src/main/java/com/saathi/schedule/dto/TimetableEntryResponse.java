package com.saathi.schedule.dto;

import com.saathi.common.enums.ActivityType;
import com.saathi.common.enums.DayOfWeek;
import com.saathi.schedule.entity.TimetableEntry;
import com.saathi.subject.dto.SubjectDto;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

public class TimetableEntryResponse {

    private UUID id;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private int durationMinutes;
    private String title;
    private ActivityType activityType;
    private SubjectDto subject;
    private boolean isActive;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;

    public TimetableEntryResponse() {
    }

    public static TimetableEntryResponse fromEntity(TimetableEntry entry) {
        TimetableEntryResponse dto = new TimetableEntryResponse();
        dto.id = entry.getId();
        dto.dayOfWeek = entry.getDayOfWeek();
        dto.startTime = entry.getStartTime();
        dto.endTime = entry.getEndTime();
        dto.durationMinutes = (int) Duration.between(entry.getStartTime(), entry.getEndTime()).toMinutes();
        dto.title = entry.getTitle();
        dto.activityType = entry.getActivityType();
        dto.subject = entry.getSubject() != null ? SubjectDto.fromEntity(entry.getSubject()) : null;
        dto.isActive = entry.isActive();
        dto.notes = entry.getNotes();
        dto.createdAt = entry.getCreatedAt();
        dto.updatedAt = entry.getUpdatedAt();
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(DayOfWeek dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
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

    public SubjectDto getSubject() {
        return subject;
    }

    public void setSubject(SubjectDto subject) {
        this.subject = subject;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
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
