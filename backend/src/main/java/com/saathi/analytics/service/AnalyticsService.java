package com.saathi.analytics.service;

import com.saathi.analytics.dto.*;
import com.saathi.common.enums.*;
import com.saathi.goal.entity.Goal;
import com.saathi.goal.repository.GoalRepository;
import com.saathi.partner.repository.PartnerConnectionRepository;
import com.saathi.schedule.entity.DailySchedule;
import com.saathi.schedule.repository.DailyScheduleRepository;
import com.saathi.session.entity.SharedSessionParticipant;
import com.saathi.session.entity.StudySession;
import com.saathi.session.repository.SharedSessionParticipantRepository;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.subject.entity.Subject;
import com.saathi.subject.repository.SubjectRepository;
import com.saathi.user.entity.User;
import com.saathi.user.entity.UserPrivacySettings;
import com.saathi.user.repository.UserPrivacySettingsRepository;
import com.saathi.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final StudySessionRepository studySessionRepository;
    private final SharedSessionParticipantRepository participantRepository;
    private final GoalRepository goalRepository;
    private final DailyScheduleRepository dailyScheduleRepository;
    private final SubjectRepository subjectRepository;
    private final StudyStreakService streakService;
    private final PartnerConnectionRepository partnerConnectionRepository;
    private final UserPrivacySettingsRepository privacySettingsRepository;
    private final UserRepository userRepository;

    public AnalyticsService(
            StudySessionRepository studySessionRepository,
            SharedSessionParticipantRepository participantRepository,
            GoalRepository goalRepository,
            DailyScheduleRepository dailyScheduleRepository,
            SubjectRepository subjectRepository,
            StudyStreakService streakService,
            PartnerConnectionRepository partnerConnectionRepository,
            UserPrivacySettingsRepository privacySettingsRepository,
            UserRepository userRepository) {
        this.studySessionRepository = studySessionRepository;
        this.participantRepository = participantRepository;
        this.goalRepository = goalRepository;
        this.dailyScheduleRepository = dailyScheduleRepository;
        this.subjectRepository = subjectRepository;
        this.streakService = streakService;
        this.partnerConnectionRepository = partnerConnectionRepository;
        this.privacySettingsRepository = privacySettingsRepository;
        this.userRepository = userRepository;
    }

    // =========================================================================
    // 1. OVERVIEW ANALYTICS
    // =========================================================================

    public AnalyticsOverviewResponse getOverview(User user, AnalyticsTimeRange range) {
        ZoneId zone = getUserZoneId(user);
        DateRange bounds = calculateDateRange(range, zone);

        // 1. Current period sessions
        List<StudySession> sessions = studySessionRepository.findByUserIdAndStartedAtBetween(
                user.getId(), bounds.startInstant, bounds.endInstant);

        int totalStudySeconds = sessions.stream()
                .filter(s -> s.getStatus() != SessionStatus.CANCELLED)
                .mapToInt(StudySession::getActualDurationSeconds)
                .sum();

        int completedSessions = (int) sessions.stream()
                .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                .count();

        int avgDurationSeconds = completedSessions > 0 ? totalStudySeconds / completedSessions : 0;

        // 2. Goal metrics
        List<Goal> userGoals = goalRepository.findAll().stream()
                .filter(g -> g.getUser().getId().equals(user.getId()))
                .filter(g -> isWithinRange(g.getCreatedAt(), bounds.startInstant, bounds.endInstant)
                        || (g.getUpdatedAt() != null && isWithinRange(g.getUpdatedAt(), bounds.startInstant, bounds.endInstant)))
                .toList();

        int completedGoals = (int) userGoals.stream().filter(g -> g.getStatus() == GoalStatus.COMPLETED).count();
        int totalGoals = userGoals.size();

        // 3. Schedule Adherence
        int adherence = calculateScheduleAdherence(user.getId(), bounds.startDate, bounds.endDate);

        // 4. Streaks
        StreakResponse streak = streakService.getStreak(user);

        // 5. Shared Study Seconds
        List<SharedSessionParticipant> sharedParts = participantRepository.findByUserIdAndJoinedAtBetween(
                user.getId(), bounds.startInstant, bounds.endInstant);
        int sharedStudySeconds = sharedParts.stream()
                .mapToInt(SharedSessionParticipant::getParticipationDurationSeconds)
                .sum();

        // 6. Period-over-period comparison
        Double studyTimeChangePct = null;
        Integer sessionsChangeCount = null;
        Integer adherenceChangePoints = null;

        if (range != AnalyticsTimeRange.TODAY) {
            DateRange priorBounds = calculatePriorDateRange(range, zone, bounds);
            List<StudySession> priorSessions = studySessionRepository.findByUserIdAndStartedAtBetween(
                    user.getId(), priorBounds.startInstant, priorBounds.endInstant);

            int priorStudySeconds = priorSessions.stream()
                    .filter(s -> s.getStatus() != SessionStatus.CANCELLED)
                    .mapToInt(StudySession::getActualDurationSeconds)
                    .sum();

            int priorCompletedSessions = (int) priorSessions.stream()
                    .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                    .count();

            int priorAdherence = calculateScheduleAdherence(user.getId(), priorBounds.startDate, priorBounds.endDate);

            if (priorStudySeconds > 0) {
                studyTimeChangePct = Math.round(((double) (totalStudySeconds - priorStudySeconds) / priorStudySeconds * 100.0) * 10.0) / 10.0;
            } else if (totalStudySeconds > 0) {
                studyTimeChangePct = 100.0;
            }

            sessionsChangeCount = completedSessions - priorCompletedSessions;
            adherenceChangePoints = adherence - priorAdherence;
        }

        return new AnalyticsOverviewResponse(
                range.name(),
                totalStudySeconds,
                completedSessions,
                avgDurationSeconds,
                completedGoals,
                totalGoals,
                adherence,
                streak.getCurrentStreakDays(),
                streak.getLongestStreakDays(),
                sharedStudySeconds,
                studyTimeChangePct,
                sessionsChangeCount,
                adherenceChangePoints
        );
    }

    // =========================================================================
    // 2. DAILY STUDY TREND
    // =========================================================================

    public StudyTrendResponse getStudyTrend(User user, AnalyticsTimeRange range) {
        ZoneId zone = getUserZoneId(user);
        DateRange bounds = calculateDateRange(range, zone);

        List<StudySession> allSessions = studySessionRepository.findByUserIdAndStartedAtBetween(
                user.getId(), bounds.startInstant, bounds.endInstant);

        List<StudyTrendPointDto> points = new ArrayList<>();
        int totalSeconds = 0;

        LocalDate current = bounds.startDate;
        while (!current.isAfter(bounds.endDate)) {
            LocalDate date = current;
            Instant dayStart = date.atStartOfDay(zone).toInstant();
            Instant dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant();

            List<StudySession> daySessions = allSessions.stream()
                    .filter(s -> isWithinRange(s.getStartedAt() != null ? s.getStartedAt() : s.getCreatedAt(), dayStart, dayEnd))
                    .filter(s -> s.getStatus() != SessionStatus.CANCELLED)
                    .toList();

            int dayStudySeconds = daySessions.stream().mapToInt(StudySession::getActualDurationSeconds).sum();
            int dayCompleted = (int) daySessions.stream().filter(s -> s.getStatus() == SessionStatus.COMPLETED).count();

            totalSeconds += dayStudySeconds;
            String dayOfWeek = date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);

            points.add(new StudyTrendPointDto(date.toString(), dayOfWeek, dayStudySeconds, dayCompleted));
            current = current.plusDays(1);
        }

        return new StudyTrendResponse(range.name(), totalSeconds, points);
    }

    // =========================================================================
    // 3. SUBJECT BREAKDOWN
    // =========================================================================

    public SubjectAnalyticsResponse getSubjectAnalytics(User user, AnalyticsTimeRange range) {
        ZoneId zone = getUserZoneId(user);
        DateRange bounds = calculateDateRange(range, zone);

        List<StudySession> sessions = studySessionRepository.findByUserIdAndStartedAtBetween(
                user.getId(), bounds.startInstant, bounds.endInstant);

        Map<UUID, List<StudySession>> bySubject = sessions.stream()
                .filter(s -> s.getStatus() != SessionStatus.CANCELLED)
                .filter(s -> s.getSubject() != null)
                .collect(Collectors.groupingBy(s -> s.getSubject().getId()));

        int totalStudySeconds = sessions.stream()
                .filter(s -> s.getStatus() != SessionStatus.CANCELLED)
                .mapToInt(StudySession::getActualDurationSeconds)
                .sum();

        List<SubjectAnalyticsItemDto> items = new ArrayList<>();

        for (Map.Entry<UUID, List<StudySession>> entry : bySubject.entrySet()) {
            List<StudySession> subjectSessions = entry.getValue();
            Subject subject = subjectSessions.get(0).getSubject();
            int subjectSeconds = subjectSessions.stream().mapToInt(StudySession::getActualDurationSeconds).sum();
            double pct = totalStudySeconds > 0 ? Math.round(((double) subjectSeconds / totalStudySeconds * 100.0) * 10.0) / 10.0 : 0.0;

            items.add(new SubjectAnalyticsItemDto(
                    subject.getId(),
                    subject.getName(),
                    subject.getColorCode(),
                    subjectSeconds,
                    pct,
                    subjectSessions.size()
            ));
        }

        // Sort descending by study time
        items.sort(Comparator.comparingInt(SubjectAnalyticsItemDto::getTotalSeconds).reversed());

        return new SubjectAnalyticsResponse(range.name(), totalStudySeconds, items);
    }

    // =========================================================================
    // 4. STUDY SESSION ANALYTICS
    // =========================================================================

    public StudySessionAnalyticsResponse getSessionAnalytics(User user, AnalyticsTimeRange range) {
        ZoneId zone = getUserZoneId(user);
        DateRange bounds = calculateDateRange(range, zone);

        List<StudySession> sessions = studySessionRepository.findByUserIdAndStartedAtBetween(
                user.getId(), bounds.startInstant, bounds.endInstant);

        int totalFocusSeconds = sessions.stream()
                .filter(s -> s.getStatus() != SessionStatus.CANCELLED)
                .mapToInt(StudySession::getActualDurationSeconds)
                .sum();

        List<StudySession> completed = sessions.stream()
                .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                .toList();

        int completedCount = completed.size();
        int cancelledCount = (int) sessions.stream().filter(s -> s.getStatus() == SessionStatus.CANCELLED).count();
        int avgDuration = completedCount > 0 ? totalFocusSeconds / completedCount : 0;

        int longestSession = completed.stream().mapToInt(StudySession::getActualDurationSeconds).max().orElse(0);
        int shortestSession = completed.stream().mapToInt(StudySession::getActualDurationSeconds).min().orElse(0);

        long daysCount = Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(bounds.startDate, bounds.endDate) + 1);
        double sessionsPerDay = Math.round(((double) completedCount / daysCount) * 10.0) / 10.0;

        List<SharedSessionParticipant> sharedParts = participantRepository.findByUserIdAndJoinedAtBetween(
                user.getId(), bounds.startInstant, bounds.endInstant);
        int sharedCount = sharedParts.size();
        int sharedSeconds = sharedParts.stream().mapToInt(SharedSessionParticipant::getParticipationDurationSeconds).sum();

        return new StudySessionAnalyticsResponse(
                range.name(),
                totalFocusSeconds,
                completedCount,
                cancelledCount,
                avgDuration,
                longestSession,
                shortestSession,
                sessionsPerDay,
                sharedCount,
                sharedSeconds
        );
    }

    // =========================================================================
    // 5. GOAL ANALYTICS
    // =========================================================================

    public GoalAnalyticsResponse getGoalAnalytics(User user, AnalyticsTimeRange range) {
        ZoneId zone = getUserZoneId(user);
        DateRange bounds = calculateDateRange(range, zone);

        List<Goal> allUserGoals = goalRepository.findAll().stream()
                .filter(g -> g.getUser().getId().equals(user.getId()))
                .toList();

        int created = (int) allUserGoals.stream()
                .filter(g -> isWithinRange(g.getCreatedAt(), bounds.startInstant, bounds.endInstant))
                .count();

        int completed = (int) allUserGoals.stream()
                .filter(g -> g.getStatus() == GoalStatus.COMPLETED)
                .filter(g -> g.getUpdatedAt() != null && isWithinRange(g.getUpdatedAt(), bounds.startInstant, bounds.endInstant))
                .count();

        int active = (int) allUserGoals.stream()
                .filter(g -> g.getStatus() == GoalStatus.IN_PROGRESS || g.getStatus() == GoalStatus.TODO)
                .count();

        Instant now = Instant.now();
        int overdue = (int) allUserGoals.stream()
                .filter(g -> g.getStatus() != GoalStatus.COMPLETED && g.getStatus() != GoalStatus.CANCELLED)
                .filter(g -> g.getTargetDate() != null && g.getTargetDate().isBefore(now))
                .count();

        int cancelled = (int) allUserGoals.stream()
                .filter(g -> g.getStatus() == GoalStatus.CANCELLED)
                .count();

        int divisor = (created > 0 ? created : (completed + active));
        int completionRate = divisor > 0 ? (int) Math.round(((double) completed / divisor) * 100.0) : 0;

        return new GoalAnalyticsResponse(
                range.name(),
                created,
                completed,
                completionRate,
                active,
                overdue,
                cancelled
        );
    }

    // =========================================================================
    // 6. SCHEDULE ANALYTICS
    // =========================================================================

    public ScheduleAnalyticsResponse getScheduleAnalytics(User user, AnalyticsTimeRange range) {
        ZoneId zone = getUserZoneId(user);
        DateRange bounds = calculateDateRange(range, zone);

        List<DailySchedule> schedules = dailyScheduleRepository.findByUserIdAndScheduleDateBetweenOrderByScheduleDateAscStartTimeAsc(
                user.getId(), bounds.startDate, bounds.endDate);

        // Filter only study-related activities
        List<DailySchedule> studySchedules = schedules.stream()
                .filter(s -> isStudyActivity(s.getActivityType()))
                .toList();

        int plannedSeconds = studySchedules.stream().mapToInt(this::calculateScheduleDurationSeconds).sum();
        int completedPlannedSeconds = studySchedules.stream()
                .filter(s -> s.getStatus() == ScheduleStatus.COMPLETED)
                .mapToInt(this::calculateScheduleDurationSeconds)
                .sum();

        int actualStudySeconds = completedPlannedSeconds;

        int completedBlocks = (int) studySchedules.stream().filter(s -> s.getStatus() == ScheduleStatus.COMPLETED).count();
        int skippedBlocks = (int) studySchedules.stream()
                .filter(s -> s.getStatus() == ScheduleStatus.SKIPPED || s.getStatus() == ScheduleStatus.CANCELLED)
                .count();

        int adherence = plannedSeconds > 0 ? (int) Math.round(((double) completedPlannedSeconds / plannedSeconds) * 100.0) : 0;

        return new ScheduleAnalyticsResponse(
                range.name(),
                plannedSeconds,
                completedPlannedSeconds,
                actualStudySeconds,
                completedBlocks,
                skippedBlocks,
                studySchedules.size(),
                adherence
        );
    }

    // =========================================================================
    // 7. EVIDENCE-BASED PRODUCTIVITY INSIGHTS
    // =========================================================================

    public InsightResponse getInsights(User user, AnalyticsTimeRange range) {
        AnalyticsOverviewResponse overview = getOverview(user, range);
        SubjectAnalyticsResponse subjects = getSubjectAnalytics(user, range);
        List<InsightItemDto> insights = new ArrayList<>();

        // 1. Top Subject Insight
        if (!subjects.getSubjects().isEmpty()) {
            SubjectAnalyticsItemDto top = subjects.getSubjects().get(0);
            insights.add(new InsightItemDto(
                    "ins-top-subject",
                    "HIGHLIGHT",
                    "Top Focus Subject",
                    String.format("%s was your most studied subject, capturing %d%% of your focus time.",
                            top.getSubjectName(), (int) Math.round(top.getPercentage())),
                    "book-open"
            ));
        }

        // 2. Study Time Growth Insight
        if (overview.getStudyTimeChangePercentage() != null) {
            double change = overview.getStudyTimeChangePercentage();
            if (change > 0) {
                insights.add(new InsightItemDto(
                        "ins-study-growth",
                        "IMPROVEMENT",
                        "Study Time Increased",
                        String.format("You studied +%.1f%% more focus time compared to the previous period.", change),
                        "trending-up"
                ));
            } else if (change < 0) {
                insights.add(new InsightItemDto(
                        "ins-study-drop",
                        "HIGHLIGHT",
                        "Study Consistency",
                        String.format("Your study time decreased by %.1f%% compared to the previous period.", Math.abs(change)),
                        "activity"
                ));
            }
        }

        // 3. Schedule Adherence Insight
        if (overview.getScheduleAdherencePercentage() > 0) {
            insights.add(new InsightItemDto(
                    "ins-schedule-adherence",
                    "SCHEDULE",
                    "Schedule Discipline",
                    String.format("You completed %d%% of your planned study blocks in this period.",
                            overview.getScheduleAdherencePercentage()),
                    "calendar"
            ));
        }

        // 4. Streak Milestone Insight
        if (overview.getCurrentStreak() > 1) {
            insights.add(new InsightItemDto(
                    "ins-streak",
                    "STREAK",
                    "Active Study Streak",
                    String.format("You're on a %d-day study streak! Keep up the daily consistency.",
                            overview.getCurrentStreak()),
                    "flame"
            ));
        }

        // 5. Fallback if insufficient data
        if (insights.isEmpty()) {
            insights.add(new InsightItemDto(
                    "ins-empty",
                    "HIGHLIGHT",
                    "Building Insights",
                    "Complete a few more study sessions and schedule blocks to unlock personalized productivity insights.",
                    "sparkles"
            ));
        }

        return new InsightResponse(insights);
    }

    // =========================================================================
    // 8. PRIVACY-AWARE PARTNER ANALYTICS
    // =========================================================================

    public PartnerAnalyticsResponse getPartnerAnalytics(User viewer, UUID partnerId, AnalyticsTimeRange range) {
        if (!partnerConnectionRepository.existsByUserIdAndPartnerIdAndStatus(viewer.getId(), partnerId, PartnerStatus.ACTIVE)) {
            throw new AccessDeniedException("You can only access analytics of active study partners");
        }

        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(partnerId).orElse(null);
        if (privacy != null && privacy.getStatsVisibility() == ScheduleVisibility.PRIVATE) {
            throw new AccessDeniedException("Partner has configured their study statistics to Private");
        }

        User partner = userRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("Partner user not found"));

        AnalyticsOverviewResponse partnerOverview = getOverview(partner, range);
        StreakResponse streak = streakService.getStreak(partner);

        // Calculate today's stats for partner
        ZoneId partnerZone = getUserZoneId(partner);
        LocalDate today = LocalDate.now(partnerZone);
        Instant todayStart = today.atStartOfDay(partnerZone).toInstant();
        Instant todayEnd = today.plusDays(1).atStartOfDay(partnerZone).toInstant();

        List<StudySession> todaySessions = studySessionRepository.findByUserIdAndStartedAtBetween(
                partnerId, todayStart, todayEnd);

        int todaySeconds = todaySessions.stream()
                .filter(s -> s.getStatus() != SessionStatus.CANCELLED)
                .mapToInt(StudySession::getActualDurationSeconds)
                .sum();

        int todayCompleted = (int) todaySessions.stream()
                .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                .count();

        int todayAdherence = calculateScheduleAdherence(partnerId, today, today);

        return new PartnerAnalyticsResponse(
                partner.getId(),
                partner.getDisplayName(),
                range.name(),
                partnerOverview.getTotalStudySeconds(),
                partnerOverview.getCompletedSessions(),
                todaySeconds,
                todayCompleted,
                todayAdherence,
                streak.getCurrentStreakDays()
        );
    }

    // =========================================================================
    // 9. INTERNAL HELPERS
    // =========================================================================

    private int calculateScheduleAdherence(UUID userId, LocalDate start, LocalDate end) {
        List<DailySchedule> schedules = dailyScheduleRepository.findByUserIdAndScheduleDateBetweenOrderByScheduleDateAscStartTimeAsc(
                userId, start, end);

        List<DailySchedule> studySchedules = schedules.stream()
                .filter(s -> isStudyActivity(s.getActivityType()))
                .toList();

        int planned = studySchedules.stream().mapToInt(this::calculateScheduleDurationSeconds).sum();
        int completed = studySchedules.stream()
                .filter(s -> s.getStatus() == ScheduleStatus.COMPLETED)
                .mapToInt(this::calculateScheduleDurationSeconds)
                .sum();

        return planned > 0 ? (int) Math.round(((double) completed / planned) * 100.0) : 0;
    }

    private int calculateScheduleDurationSeconds(DailySchedule s) {
        if (s == null || s.getStartTime() == null || s.getEndTime() == null) return 0;
        long secs = java.time.Duration.between(s.getStartTime(), s.getEndTime()).getSeconds();
        return (int) Math.max(0, secs);
    }

    private boolean isStudyActivity(ActivityType type) {
        return type == ActivityType.STUDY || type == ActivityType.CLASS || type == ActivityType.ASSIGNMENT;
    }

    private boolean isWithinRange(Instant target, Instant start, Instant end) {
        if (target == null) return false;
        return !target.isBefore(start) && target.isBefore(end);
    }

    private ZoneId getUserZoneId(User user) {
        if (user.getTimezone() != null && !user.getTimezone().isBlank()) {
            try {
                return ZoneId.of(user.getTimezone());
            } catch (Exception e) {
                return ZoneId.of("UTC");
            }
        }
        return ZoneId.of("UTC");
    }

    private DateRange calculateDateRange(AnalyticsTimeRange range, ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        LocalDate start;
        LocalDate end = today;

        switch (range) {
            case TODAY -> start = today;
            case DAYS_7 -> start = today.minusDays(6);
            case DAYS_30 -> start = today.minusDays(29);
            case DAYS_90 -> start = today.minusDays(89);
            default -> start = today.minusDays(6);
        }

        Instant startInstant = start.atStartOfDay(zone).toInstant();
        Instant endInstant = end.plusDays(1).atStartOfDay(zone).toInstant();

        return new DateRange(start, end, startInstant, endInstant);
    }

    private DateRange calculatePriorDateRange(AnalyticsTimeRange range, ZoneId zone, DateRange currentBounds) {
        long days = java.time.temporal.ChronoUnit.DAYS.between(currentBounds.startDate, currentBounds.endDate) + 1;
        LocalDate priorEnd = currentBounds.startDate.minusDays(1);
        LocalDate priorStart = priorEnd.minusDays(days - 1);

        Instant startInstant = priorStart.atStartOfDay(zone).toInstant();
        Instant endInstant = priorEnd.plusDays(1).atStartOfDay(zone).toInstant();

        return new DateRange(priorStart, priorEnd, startInstant, endInstant);
    }

    private record DateRange(LocalDate startDate, LocalDate endDate, Instant startInstant, Instant endInstant) {}
}
