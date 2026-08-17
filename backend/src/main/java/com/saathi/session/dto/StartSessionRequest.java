package com.saathi.session.dto;

import com.saathi.common.enums.SessionType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;


public class StartSessionRequest {

    @NotNull(message = "Subject ID is required")
    private UUID subjectId;

    @NotNull(message = "Session type is required")
    private SessionType sessionType = SessionType.POMODORO;

    @Min(value = 60, message = "Minimum duration is 60 seconds (1 minute)")
    @Max(value = 28800, message = "Maximum duration is 28,800 seconds (8 hours)")
    private int plannedDurationSeconds = 1500;

    @Size(max = 500, message = "Objective must not exceed 500 characters")
    private String objective;

    // Optional: link this focus session to an existing goal
    private UUID goalId;

    // Optional: link this focus session to a scheduled activity
    private UUID dailyScheduleId;

    public StartSessionRequest() {
    }

    public StartSessionRequest(UUID subjectId, SessionType sessionType, int plannedDurationSeconds, String objective) {
        this.subjectId = subjectId;
        this.sessionType = sessionType != null ? sessionType : SessionType.POMODORO;
        this.plannedDurationSeconds = plannedDurationSeconds > 0 ? plannedDurationSeconds : 1500;
        this.objective = objective;
        this.goalId = null;
        this.dailyScheduleId = null;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(UUID subjectId) {
        this.subjectId = subjectId;
    }

    public SessionType getSessionType() {
        return sessionType;
    }

    public void setSessionType(SessionType sessionType) {
        this.sessionType = sessionType;
    }

    public int getPlannedDurationSeconds() {
        return plannedDurationSeconds;
    }

    public void setPlannedDurationSeconds(int plannedDurationSeconds) {
        this.plannedDurationSeconds = plannedDurationSeconds;
    }

    public String getObjective() {
        return objective;
    }

    public void setObjective(String objective) {
        this.objective = objective;
    }

    public UUID getGoalId() {
        return goalId;
    }

    public void setGoalId(UUID goalId) {
        this.goalId = goalId;
    }

    public UUID getDailyScheduleId() {
        return dailyScheduleId;
    }

    public void setDailyScheduleId(UUID dailyScheduleId) {
        this.dailyScheduleId = dailyScheduleId;
    }
}
