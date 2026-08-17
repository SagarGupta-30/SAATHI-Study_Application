package com.saathi.goal.dto;

import com.saathi.common.enums.GoalPriority;
import com.saathi.common.enums.GoalStatus;
import com.saathi.common.enums.GoalType;
import com.saathi.goal.entity.Goal;
import com.saathi.subject.dto.SubjectDto;

import java.time.Instant;
import java.util.UUID;

public class GoalResponse {

    private UUID id;
    private String title;
    private String description;
    private SubjectDto subject;
    private GoalType goalType;
    private GoalPriority priority;
    private GoalStatus status;
    private int progress;
    private Instant targetDate;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public GoalResponse() {}

    public static GoalResponse fromEntity(Goal g) {
        GoalResponse dto = new GoalResponse();
        dto.id = g.getId();
        dto.title = g.getTitle();
        dto.description = g.getDescription();
        dto.subject = g.getSubject() != null ? SubjectDto.fromEntity(g.getSubject()) : null;
        dto.goalType = g.getGoalType();
        dto.priority = g.getPriority();
        dto.status = g.getStatus();
        dto.progress = g.getProgress();
        dto.targetDate = g.getTargetDate();
        dto.completedAt = g.getCompletedAt();
        dto.createdAt = g.getCreatedAt();
        dto.updatedAt = g.getUpdatedAt();
        return dto;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public SubjectDto getSubject() { return subject; }
    public void setSubject(SubjectDto subject) { this.subject = subject; }

    public GoalType getGoalType() { return goalType; }
    public void setGoalType(GoalType goalType) { this.goalType = goalType; }

    public GoalPriority getPriority() { return priority; }
    public void setPriority(GoalPriority priority) { this.priority = priority; }

    public GoalStatus getStatus() { return status; }
    public void setStatus(GoalStatus status) { this.status = status; }

    public int getProgress() { return progress; }
    public void setProgress(int progress) { this.progress = progress; }

    public Instant getTargetDate() { return targetDate; }
    public void setTargetDate(Instant targetDate) { this.targetDate = targetDate; }

    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
