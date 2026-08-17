package com.saathi.goal.dto;

import java.util.List;

public class TodayGoalsSummaryResponse {

    private List<GoalResponse> goals;
    private int totalCount;
    private int completedCount;
    private long activeGoalCount;
    private long overdueGoalCount;

    public TodayGoalsSummaryResponse() {}

    public TodayGoalsSummaryResponse(
            List<GoalResponse> goals,
            int completedCount,
            long activeGoalCount,
            long overdueGoalCount) {
        this.goals = goals;
        this.totalCount = goals != null ? goals.size() : 0;
        this.completedCount = completedCount;
        this.activeGoalCount = activeGoalCount;
        this.overdueGoalCount = overdueGoalCount;
    }

    public List<GoalResponse> getGoals() { return goals; }
    public void setGoals(List<GoalResponse> goals) { this.goals = goals; }

    public int getTotalCount() { return totalCount; }
    public void setTotalCount(int totalCount) { this.totalCount = totalCount; }

    public int getCompletedCount() { return completedCount; }
    public void setCompletedCount(int completedCount) { this.completedCount = completedCount; }

    public long getActiveGoalCount() { return activeGoalCount; }
    public void setActiveGoalCount(long activeGoalCount) { this.activeGoalCount = activeGoalCount; }

    public long getOverdueGoalCount() { return overdueGoalCount; }
    public void setOverdueGoalCount(long overdueGoalCount) { this.overdueGoalCount = overdueGoalCount; }
}
