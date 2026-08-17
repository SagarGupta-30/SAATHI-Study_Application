package com.saathi.analytics.dto;

import java.util.UUID;

public class PartnerAnalyticsResponse {

    private UUID partnerId;
    private String partnerDisplayName;
    private String range;
    private int totalStudySeconds;
    private int completedSessions;
    private int todayFocusSeconds;
    private int todayCompletedSessions;
    private Integer todayAdherencePercentage;
    private int currentStreak;

    public PartnerAnalyticsResponse() {
    }

    public PartnerAnalyticsResponse(UUID partnerId, String partnerDisplayName, String range, int totalStudySeconds, int completedSessions, int todayFocusSeconds, int todayCompletedSessions, Integer todayAdherencePercentage, int currentStreak) {
        this.partnerId = partnerId;
        this.partnerDisplayName = partnerDisplayName;
        this.range = range;
        this.totalStudySeconds = totalStudySeconds;
        this.completedSessions = completedSessions;
        this.todayFocusSeconds = todayFocusSeconds;
        this.todayCompletedSessions = todayCompletedSessions;
        this.todayAdherencePercentage = todayAdherencePercentage;
        this.currentStreak = currentStreak;
    }

    public UUID getPartnerId() {
        return partnerId;
    }

    public void setPartnerId(UUID partnerId) {
        this.partnerId = partnerId;
    }

    public String getPartnerDisplayName() {
        return partnerDisplayName;
    }

    public void setPartnerDisplayName(String partnerDisplayName) {
        this.partnerDisplayName = partnerDisplayName;
    }

    public String getRange() {
        return range;
    }

    public void setRange(String range) {
        this.range = range;
    }

    public int getTotalStudySeconds() {
        return totalStudySeconds;
    }

    public void setTotalStudySeconds(int totalStudySeconds) {
        this.totalStudySeconds = totalStudySeconds;
    }

    public int getCompletedSessions() {
        return completedSessions;
    }

    public void setCompletedSessions(int completedSessions) {
        this.completedSessions = completedSessions;
    }

    public int getTodayFocusSeconds() {
        return todayFocusSeconds;
    }

    public void setTodayFocusSeconds(int todayFocusSeconds) {
        this.todayFocusSeconds = todayFocusSeconds;
    }

    public int getTodayCompletedSessions() {
        return todayCompletedSessions;
    }

    public void setTodayCompletedSessions(int todayCompletedSessions) {
        this.todayCompletedSessions = todayCompletedSessions;
    }

    public Integer getTodayAdherencePercentage() {
        return todayAdherencePercentage;
    }

    public void setTodayAdherencePercentage(Integer todayAdherencePercentage) {
        this.todayAdherencePercentage = todayAdherencePercentage;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public void setCurrentStreak(int currentStreak) {
        this.currentStreak = currentStreak;
    }
}
