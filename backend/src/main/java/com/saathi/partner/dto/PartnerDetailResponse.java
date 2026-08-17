package com.saathi.partner.dto;

import com.saathi.subject.dto.SubjectDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class PartnerDetailResponse {

    private UUID userId;
    private String displayName;
    private String firstName;
    private String lastName;
    private String institution;
    private String profileImageUrl;
    private Instant establishedAt;
    private String connectionStatus;

    // Privacy indicators
    private String scheduleVisibility;
    private String sessionVisibility;
    private String statsVisibility;

    // Permitted data
    private List<SubjectDto> subjects;
    private Integer todayFocusSeconds;
    private Integer todayCompletedSessions;
    private Integer todayCompletedGoals;
    private Double todayAdherencePercentage;

    // Live study snapshot
    private String studyStatus; // STUDYING, OFFLINE, PRIVATE
    private String currentSubjectName;

    public PartnerDetailResponse() {
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getInstitution() {
        return institution;
    }

    public void setInstitution(String institution) {
        this.institution = institution;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public Instant getEstablishedAt() {
        return establishedAt;
    }

    public void setEstablishedAt(Instant establishedAt) {
        this.establishedAt = establishedAt;
    }

    public String getConnectionStatus() {
        return connectionStatus;
    }

    public void setConnectionStatus(String connectionStatus) {
        this.connectionStatus = connectionStatus;
    }

    public String getScheduleVisibility() {
        return scheduleVisibility;
    }

    public void setScheduleVisibility(String scheduleVisibility) {
        this.scheduleVisibility = scheduleVisibility;
    }

    public String getSessionVisibility() {
        return sessionVisibility;
    }

    public void setSessionVisibility(String sessionVisibility) {
        this.sessionVisibility = sessionVisibility;
    }

    public String getStatsVisibility() {
        return statsVisibility;
    }

    public void setStatsVisibility(String statsVisibility) {
        this.statsVisibility = statsVisibility;
    }

    public List<SubjectDto> getSubjects() {
        return subjects;
    }

    public void setSubjects(List<SubjectDto> subjects) {
        this.subjects = subjects;
    }

    public Integer getTodayFocusSeconds() {
        return todayFocusSeconds;
    }

    public void setTodayFocusSeconds(Integer todayFocusSeconds) {
        this.todayFocusSeconds = todayFocusSeconds;
    }

    public Integer getTodayCompletedSessions() {
        return todayCompletedSessions;
    }

    public void setTodayCompletedSessions(Integer todayCompletedSessions) {
        this.todayCompletedSessions = todayCompletedSessions;
    }

    public Integer getTodayCompletedGoals() {
        return todayCompletedGoals;
    }

    public void setTodayCompletedGoals(Integer todayCompletedGoals) {
        this.todayCompletedGoals = todayCompletedGoals;
    }

    public Double getTodayAdherencePercentage() {
        return todayAdherencePercentage;
    }

    public void setTodayAdherencePercentage(Double todayAdherencePercentage) {
        this.todayAdherencePercentage = todayAdherencePercentage;
    }

    public String getStudyStatus() {
        return studyStatus;
    }

    public void setStudyStatus(String studyStatus) {
        this.studyStatus = studyStatus;
    }

    public String getCurrentSubjectName() {
        return currentSubjectName;
    }

    public void setCurrentSubjectName(String currentSubjectName) {
        this.currentSubjectName = currentSubjectName;
    }
}
