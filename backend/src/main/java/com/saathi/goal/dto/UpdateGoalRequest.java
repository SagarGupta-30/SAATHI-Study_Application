package com.saathi.goal.dto;

import com.saathi.common.enums.GoalPriority;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public class UpdateGoalRequest {

    @Size(min = 1, max = 200, message = "Title must be between 1 and 200 characters")
    private String title;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    private UUID subjectId;
    private boolean clearSubject = false;

    private GoalPriority priority;

    private Instant targetDate;
    private boolean clearTargetDate = false;

    @Min(value = 0, message = "Progress cannot be less than 0")
    @Max(value = 100, message = "Progress cannot exceed 100")
    private Integer progress;

    public UpdateGoalRequest() {}

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public UUID getSubjectId() { return subjectId; }
    public void setSubjectId(UUID subjectId) { this.subjectId = subjectId; }

    public boolean isClearSubject() { return clearSubject; }
    public void setClearSubject(boolean clearSubject) { this.clearSubject = clearSubject; }

    public GoalPriority getPriority() { return priority; }
    public void setPriority(GoalPriority priority) { this.priority = priority; }

    public Instant getTargetDate() { return targetDate; }
    public void setTargetDate(Instant targetDate) { this.targetDate = targetDate; }

    public boolean isClearTargetDate() { return clearTargetDate; }
    public void setClearTargetDate(boolean clearTargetDate) { this.clearTargetDate = clearTargetDate; }

    public Integer getProgress() { return progress; }
    public void setProgress(Integer progress) { this.progress = progress; }
}
