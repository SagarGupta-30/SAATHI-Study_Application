package com.saathi.goal.dto;

import com.saathi.common.enums.GoalPriority;
import com.saathi.common.enums.GoalType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public class CreateGoalRequest {

    @NotBlank(message = "Goal title is required")
    @Size(min = 1, max = 200, message = "Title must be between 1 and 200 characters")
    private String title;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    private UUID subjectId;

    @NotNull(message = "Goal type is required")
    private GoalType goalType = GoalType.PERSONAL;

    @NotNull(message = "Priority is required")
    private GoalPriority priority = GoalPriority.MEDIUM;

    private Instant targetDate;

    public CreateGoalRequest() {}

    public CreateGoalRequest(String title, String description, UUID subjectId, GoalType goalType, GoalPriority priority, Instant targetDate) {
        this.title = title;
        this.description = description;
        this.subjectId = subjectId;
        this.goalType = goalType != null ? goalType : GoalType.PERSONAL;
        this.priority = priority != null ? priority : GoalPriority.MEDIUM;
        this.targetDate = targetDate;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public UUID getSubjectId() { return subjectId; }
    public void setSubjectId(UUID subjectId) { this.subjectId = subjectId; }

    public GoalType getGoalType() { return goalType; }
    public void setGoalType(GoalType goalType) { this.goalType = goalType; }

    public GoalPriority getPriority() { return priority; }
    public void setPriority(GoalPriority priority) { this.priority = priority; }

    public Instant getTargetDate() { return targetDate; }
    public void setTargetDate(Instant targetDate) { this.targetDate = targetDate; }
}
