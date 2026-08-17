package com.saathi.session.service;

import com.saathi.common.enums.ScheduleStatus;
import com.saathi.common.enums.SessionStatus;
import com.saathi.goal.entity.Goal;
import com.saathi.goal.repository.GoalRepository;
import com.saathi.schedule.entity.DailySchedule;
import com.saathi.schedule.repository.DailyScheduleRepository;
import com.saathi.session.dto.StartSessionRequest;
import com.saathi.session.dto.StudySessionResponse;
import com.saathi.session.dto.TodayFocusSummaryResponse;
import com.saathi.session.entity.StudySession;
import com.saathi.session.entity.StudySessionInterval;
import com.saathi.session.exception.ActiveSessionConflictException;
import com.saathi.session.repository.StudySessionIntervalRepository;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.subject.entity.Subject;
import com.saathi.subject.repository.SubjectRepository;
import com.saathi.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class StudySessionService {

    private static final List<SessionStatus> ACTIVE_STATUSES = List.of(SessionStatus.RUNNING, SessionStatus.PAUSED);

    private final StudySessionRepository studySessionRepository;
    private final StudySessionIntervalRepository intervalRepository;
    private final SubjectRepository subjectRepository;
    private final GoalRepository goalRepository;
    private final DailyScheduleRepository dailyScheduleRepository;
    private final com.saathi.presence.service.PresenceService presenceService;
    private final com.saathi.activity.service.ActivityService activityService;
    private final com.saathi.notification.service.NotificationService notificationService;
    private final com.saathi.analytics.service.StudyStreakService streakService;

    public StudySessionService(
            StudySessionRepository studySessionRepository,
            StudySessionIntervalRepository intervalRepository,
            SubjectRepository subjectRepository,
            GoalRepository goalRepository,
            DailyScheduleRepository dailyScheduleRepository,
            @org.springframework.context.annotation.Lazy com.saathi.presence.service.PresenceService presenceService,
            com.saathi.activity.service.ActivityService activityService,
            com.saathi.notification.service.NotificationService notificationService,
            com.saathi.analytics.service.StudyStreakService streakService) {
        this.studySessionRepository = studySessionRepository;
        this.intervalRepository = intervalRepository;
        this.subjectRepository = subjectRepository;
        this.goalRepository = goalRepository;
        this.dailyScheduleRepository = dailyScheduleRepository;
        this.presenceService = presenceService;
        this.activityService = activityService;
        this.notificationService = notificationService;
        this.streakService = streakService;
    }

    @Transactional
    public StudySessionResponse startSession(User user, StartSessionRequest request) {
        // 1. Enforce Active Session Conflict Rule
        Optional<StudySession> activeOpt = studySessionRepository.findFirstByUserIdAndStatusIn(user.getId(), ACTIVE_STATUSES);
        if (activeOpt.isPresent()) {
            throw new ActiveSessionConflictException("You already have an active study session. Complete or cancel it before starting a new one.");
        }

        // 2. Validate Subject Ownership
        Subject subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Subject not found"));

        if (subject.getUser() == null || !subject.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Subject not found or access denied");
        }

        // 3. Create Session Entity
        StudySession session = new StudySession(
                user,
                subject,
                request.getSessionType(),
                request.getPlannedDurationSeconds(),
                request.getObjective() != null ? request.getObjective().trim() : null
        );

        // 4. Optionally link to a user-owned goal
        if (request.getGoalId() != null) {
            Goal goal = goalRepository.findById(request.getGoalId())
                    .orElseThrow(() -> new IllegalArgumentException("Goal not found"));
            if (!goal.getUser().getId().equals(user.getId())) {
                throw new IllegalArgumentException("Goal not found or access denied");
            }
            session.setGoal(goal);
        }

        // 5. Optionally link to a user-owned daily schedule
        if (request.getDailyScheduleId() != null) {
            DailySchedule dailySchedule = dailyScheduleRepository.findById(request.getDailyScheduleId())
                    .orElseThrow(() -> new IllegalArgumentException("Daily schedule not found"));
            if (!dailySchedule.getUser().getId().equals(user.getId())) {
                throw new IllegalArgumentException("Daily schedule not found or access denied");
            }
            session.setDailySchedule(dailySchedule);
            if (dailySchedule.getStatus() == ScheduleStatus.PLANNED) {
                dailySchedule.setStatus(ScheduleStatus.IN_PROGRESS);
                dailyScheduleRepository.save(dailySchedule);
            }
        }

        StudySession savedSession = studySessionRepository.save(session);

        // 6. Save Initial Interval
        StudySessionInterval interval = new StudySessionInterval(savedSession, savedSession.getStartedAt());
        intervalRepository.save(interval);

        // 7. Update Presence
        if (presenceService != null) {
            presenceService.setUserStudying(user, savedSession.getId(), savedSession.getSubject().getName(), savedSession.getSubject().getColorCode(), null);
        }

        return StudySessionResponse.fromEntity(savedSession);
    }

    @Transactional(readOnly = true)
    public Optional<StudySessionResponse> getActiveSession(User user) {
        return studySessionRepository.findFirstByUserIdAndStatusIn(user.getId(), ACTIVE_STATUSES)
                .map(StudySessionResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public StudySessionResponse getSessionById(User user, UUID sessionId) {
        StudySession session = studySessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Study session not found"));

        if (!session.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Study session not found or access denied");
        }
        return StudySessionResponse.fromEntity(session);
    }

    @Transactional
    public StudySessionResponse pauseSession(User user, UUID sessionId) {
        StudySession session = getSessionEntityAndVerifyOwner(user, sessionId);

        if (session.getStatus() != SessionStatus.RUNNING) {
            throw new IllegalArgumentException("Cannot pause a session that is not RUNNING. Current status: " + session.getStatus());
        }

        Instant now = Instant.now();
        if (session.getLastResumedAt() != null) {
            long segmentSeconds = Duration.between(session.getLastResumedAt(), now).getSeconds();
            if (segmentSeconds > 0) {
                session.setAccumulatedSeconds(session.getAccumulatedSeconds() + (int) segmentSeconds);
            }
        }

        session.setStatus(SessionStatus.PAUSED);
        session.setLastResumedAt(null);

        // Close current open interval
        closeOpenInterval(session, now);

        StudySession updated = studySessionRepository.save(session);
        if (presenceService != null) {
            presenceService.setUserPaused(user);
        }
        return StudySessionResponse.fromEntity(updated);
    }

    @Transactional
    public StudySessionResponse resumeSession(User user, UUID sessionId) {
        StudySession session = getSessionEntityAndVerifyOwner(user, sessionId);

        if (session.getStatus() != SessionStatus.PAUSED) {
            throw new IllegalArgumentException("Cannot resume a session that is not PAUSED. Current status: " + session.getStatus());
        }

        Instant now = Instant.now();
        session.setStatus(SessionStatus.RUNNING);
        session.setLastResumedAt(now);

        // Open new interval
        StudySessionInterval newInterval = new StudySessionInterval(session, now);
        intervalRepository.save(newInterval);

        StudySession updated = studySessionRepository.save(session);
        if (presenceService != null) {
            presenceService.setUserResumed(user, session.getSubject().getName(), session.getSubject().getColorCode(), null);
        }
        return StudySessionResponse.fromEntity(updated);
    }

    @Transactional
    public StudySessionResponse completeSession(User user, UUID sessionId) {
        StudySession session = getSessionEntityAndVerifyOwner(user, sessionId);

        if (session.getStatus() != SessionStatus.RUNNING && session.getStatus() != SessionStatus.PAUSED) {
            throw new IllegalArgumentException("Cannot complete a session with status: " + session.getStatus());
        }

        Instant now = Instant.now();
        if (session.getStatus() == SessionStatus.RUNNING && session.getLastResumedAt() != null) {
            long segmentSeconds = Duration.between(session.getLastResumedAt(), now).getSeconds();
            if (segmentSeconds > 0) {
                session.setAccumulatedSeconds(session.getAccumulatedSeconds() + (int) segmentSeconds);
            }
            closeOpenInterval(session, now);
        }

        session.setActualDurationSeconds(session.getAccumulatedSeconds());
        session.setStatus(SessionStatus.COMPLETED);
        session.setCompletedAt(now);
        session.setLastResumedAt(null);

        if (session.getDailySchedule() != null) {
            DailySchedule ds = session.getDailySchedule();
            if (ds.getStatus() != ScheduleStatus.COMPLETED) {
                ds.setStatus(ScheduleStatus.COMPLETED);
                dailyScheduleRepository.save(ds);
            }
        }

        StudySession updated = studySessionRepository.save(session);
        if (presenceService != null) {
            presenceService.setUserOnline(user);
        }

        if (activityService != null) {
            int durationMins = Math.max(1, updated.getActualDurationSeconds() / 60);
            String subName = updated.getSubject() != null ? updated.getSubject().getName() : "Focus";
            String desc = "Completed a " + durationMins + "-minute " + subName + " focus session.";
            activityService.recordActivity(
                    user,
                    null,
                    com.saathi.common.enums.ActivityEventType.FOCUS_SESSION_COMPLETED,
                    desc,
                    updated.getId(),
                    "STUDY_SESSION",
                    null
            );
        }

        if (streakService != null && notificationService != null) {
            try {
                var streak = streakService.calculateAndSaveStreak(user);
                int days = streak.getCurrentStreakDays();
                if (days == 3 || days == 7 || days == 14 || days == 30 || days == 60 || days == 100) {
                    String milestoneKey = "STREAK_" + days;
                    var event = activityService != null ? activityService.recordActivity(
                            user,
                            null,
                            com.saathi.common.enums.ActivityEventType.STREAK_MILESTONE,
                            "Reached a " + days + "-day study streak milestone!",
                            null,
                            "STREAK",
                            milestoneKey
                    ) : null;
                    if (event != null) {
                        notificationService.createNotification(
                                user,
                                null,
                                com.saathi.common.enums.NotificationType.STREAK_MILESTONE,
                                "Streak Milestone Reached!",
                                "You reached a " + days + "-day study streak! Keep up the great consistency.",
                                null,
                                "STREAK"
                        );
                    }
                }
            } catch (Exception e) {
                // Streak milestone check is best-effort
            }
        }

        return StudySessionResponse.fromEntity(updated);
    }

    @Transactional
    public StudySessionResponse cancelSession(User user, UUID sessionId) {
        StudySession session = getSessionEntityAndVerifyOwner(user, sessionId);

        if (session.getStatus() != SessionStatus.RUNNING && session.getStatus() != SessionStatus.PAUSED) {
            throw new IllegalArgumentException("Cannot cancel a session with status: " + session.getStatus());
        }

        Instant now = Instant.now();
        if (session.getStatus() == SessionStatus.RUNNING && session.getLastResumedAt() != null) {
            long segmentSeconds = Duration.between(session.getLastResumedAt(), now).getSeconds();
            if (segmentSeconds > 0) {
                session.setAccumulatedSeconds(session.getAccumulatedSeconds() + (int) segmentSeconds);
            }
            closeOpenInterval(session, now);
        }

        session.setActualDurationSeconds(session.getAccumulatedSeconds());
        session.setStatus(SessionStatus.CANCELLED);
        session.setCompletedAt(now);
        session.setLastResumedAt(null);

        StudySession updated = studySessionRepository.save(session);
        if (presenceService != null) {
            presenceService.setUserOnline(user);
        }
        return StudySessionResponse.fromEntity(updated);
    }

    @Transactional(readOnly = true)
    public Page<StudySessionResponse> getSessionHistory(User user, UUID subjectId, SessionStatus status, Pageable pageable) {
        Page<StudySession> page;
        if (subjectId != null) {
            page = studySessionRepository.findByUserIdAndSubjectIdOrderByCreatedAtDesc(user.getId(), subjectId, pageable);
        } else if (status != null) {
            page = studySessionRepository.findByUserIdAndStatusOrderByCreatedAtDesc(user.getId(), status, pageable);
        } else {
            page = studySessionRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);
        }
        return page.map(StudySessionResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public TodayFocusSummaryResponse getTodayFocusSummary(User user) {
        Instant startOfToday = LocalDate.now(ZoneId.of("UTC")).atStartOfDay(ZoneId.of("UTC")).toInstant();
        int todaySeconds = studySessionRepository.sumActualDurationSecondsByUserAndCompletedAtAfter(user.getId(), startOfToday);
        int completedCount = studySessionRepository.countCompletedSessionsByUserAndCompletedAtAfter(user.getId(), startOfToday);

        StudySessionResponse activeSession = getActiveSession(user).orElse(null);

        return new TodayFocusSummaryResponse(todaySeconds, completedCount, activeSession);
    }

    private StudySession getSessionEntityAndVerifyOwner(User user, UUID sessionId) {
        StudySession session = studySessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Study session not found"));

        if (!session.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Study session not found or access denied");
        }
        return session;
    }

    private void closeOpenInterval(StudySession session, Instant endedAt) {
        List<StudySessionInterval> intervals = intervalRepository.findBySessionIdOrderByStartedAtAsc(session.getId());
        if (!intervals.isEmpty()) {
            StudySessionInterval lastInterval = intervals.get(intervals.size() - 1);
            if (lastInterval.getEndedAt() == null) {
                lastInterval.setEndedAt(endedAt);
                long duration = Duration.between(lastInterval.getStartedAt(), endedAt).getSeconds();
                lastInterval.setDurationSeconds(duration > 0 ? (int) duration : 0);
                intervalRepository.save(lastInterval);
            }
        }
    }
}
