package com.saathi.session.dto;

public class TodayFocusSummaryResponse {

    private int todayFocusSeconds;
    private int completedSessionCount;
    private StudySessionResponse activeSession;

    public TodayFocusSummaryResponse() {
    }

    public TodayFocusSummaryResponse(int todayFocusSeconds, int completedSessionCount, StudySessionResponse activeSession) {
        this.todayFocusSeconds = todayFocusSeconds;
        this.completedSessionCount = completedSessionCount;
        this.activeSession = activeSession;
    }

    public int getTodayFocusSeconds() {
        return todayFocusSeconds;
    }

    public void setTodayFocusSeconds(int todayFocusSeconds) {
        this.todayFocusSeconds = todayFocusSeconds;
    }

    public int getCompletedSessionCount() {
        return completedSessionCount;
    }

    public void setCompletedSessionCount(int completedSessionCount) {
        this.completedSessionCount = completedSessionCount;
    }

    public StudySessionResponse getActiveSession() {
        return activeSession;
    }

    public void setActiveSession(StudySessionResponse activeSession) {
        this.activeSession = activeSession;
    }
}
