package com.saathi.planning.dto;

import com.saathi.goal.dto.GoalResponse;
import com.saathi.schedule.dto.DailyScheduleResponse;
import com.saathi.session.dto.StudySessionResponse;

import java.time.LocalDate;
import java.util.List;

public class TodayPlanResponse {

    private LocalDate date;
    private NextActivityDto nextActivity;
    private List<DailyScheduleResponse> upcomingStudyBlocks;
    private List<GoalResponse> todayGoals;
    private int plannedStudyMinutes;
    private int completedStudyMinutes;
    private int remainingPlannedStudyMinutes;
    private int adherencePercentage;
    private int missedBlocksCount;
    private StudySessionResponse activeSession;

    public TodayPlanResponse() {
    }

    public TodayPlanResponse(
            LocalDate date,
            NextActivityDto nextActivity,
            List<DailyScheduleResponse> upcomingStudyBlocks,
            List<GoalResponse> todayGoals,
            int plannedStudyMinutes,
            int completedStudyMinutes,
            int remainingPlannedStudyMinutes,
            int adherencePercentage,
            int missedBlocksCount,
            StudySessionResponse activeSession) {
        this.date = date;
        this.nextActivity = nextActivity;
        this.upcomingStudyBlocks = upcomingStudyBlocks;
        this.todayGoals = todayGoals;
        this.plannedStudyMinutes = plannedStudyMinutes;
        this.completedStudyMinutes = completedStudyMinutes;
        this.remainingPlannedStudyMinutes = remainingPlannedStudyMinutes;
        this.adherencePercentage = adherencePercentage;
        this.missedBlocksCount = missedBlocksCount;
        this.activeSession = activeSession;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public NextActivityDto getNextActivity() {
        return nextActivity;
    }

    public void setNextActivity(NextActivityDto nextActivity) {
        this.nextActivity = nextActivity;
    }

    public List<DailyScheduleResponse> getUpcomingStudyBlocks() {
        return upcomingStudyBlocks;
    }

    public void setUpcomingStudyBlocks(List<DailyScheduleResponse> upcomingStudyBlocks) {
        this.upcomingStudyBlocks = upcomingStudyBlocks;
    }

    public List<GoalResponse> getTodayGoals() {
        return todayGoals;
    }

    public void setTodayGoals(List<GoalResponse> todayGoals) {
        this.todayGoals = todayGoals;
    }

    public int getPlannedStudyMinutes() {
        return plannedStudyMinutes;
    }

    public void setPlannedStudyMinutes(int plannedStudyMinutes) {
        this.plannedStudyMinutes = plannedStudyMinutes;
    }

    public int getCompletedStudyMinutes() {
        return completedStudyMinutes;
    }

    public void setCompletedStudyMinutes(int completedStudyMinutes) {
        this.completedStudyMinutes = completedStudyMinutes;
    }

    public int getRemainingPlannedStudyMinutes() {
        return remainingPlannedStudyMinutes;
    }

    public void setRemainingPlannedStudyMinutes(int remainingPlannedStudyMinutes) {
        this.remainingPlannedStudyMinutes = remainingPlannedStudyMinutes;
    }

    public int getAdherencePercentage() {
        return adherencePercentage;
    }

    public void setAdherencePercentage(int adherencePercentage) {
        this.adherencePercentage = adherencePercentage;
    }

    public int getMissedBlocksCount() {
        return missedBlocksCount;
    }

    public void setMissedBlocksCount(int missedBlocksCount) {
        this.missedBlocksCount = missedBlocksCount;
    }

    public StudySessionResponse getActiveSession() {
        return activeSession;
    }

    public void setActiveSession(StudySessionResponse activeSession) {
        this.activeSession = activeSession;
    }
}
