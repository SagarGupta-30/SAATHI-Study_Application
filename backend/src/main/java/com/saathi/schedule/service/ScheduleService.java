package com.saathi.schedule.service;

import com.saathi.common.enums.ActivityType;
import com.saathi.common.enums.DayOfWeek;
import com.saathi.common.enums.ScheduleStatus;
import com.saathi.goal.entity.Goal;
import com.saathi.goal.repository.GoalRepository;
import com.saathi.schedule.dto.*;
import com.saathi.schedule.entity.DailySchedule;
import com.saathi.schedule.entity.TimetableEntry;
import com.saathi.schedule.repository.DailyScheduleRepository;
import com.saathi.schedule.repository.TimetableEntryRepository;
import com.saathi.session.entity.StudySession;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.subject.entity.Subject;
import com.saathi.subject.repository.SubjectRepository;
import com.saathi.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ScheduleService {

    private final TimetableEntryRepository timetableRepository;
    private final DailyScheduleRepository dailyScheduleRepository;
    private final SubjectRepository subjectRepository;
    private final GoalRepository goalRepository;
    private final StudySessionRepository studySessionRepository;
    private final com.saathi.activity.service.ActivityService activityService;

    public ScheduleService(
            TimetableEntryRepository timetableRepository,
            DailyScheduleRepository dailyScheduleRepository,
            SubjectRepository subjectRepository,
            GoalRepository goalRepository,
            StudySessionRepository studySessionRepository,
            @org.springframework.context.annotation.Lazy com.saathi.activity.service.ActivityService activityService) {
        this.timetableRepository = timetableRepository;
        this.dailyScheduleRepository = dailyScheduleRepository;
        this.subjectRepository = subjectRepository;
        this.goalRepository = goalRepository;
        this.studySessionRepository = studySessionRepository;
        this.activityService = activityService;
    }

    // =========================================================================
    // 1. TIMETABLE OPERATIONS
    // =========================================================================

    @Transactional
    public TimetableEntryResponse createTimetableEntry(User user, TimetableEntryRequest request) {
        validateTimes(request.getStartTime(), request.getEndTime());
        Subject subject = resolveAndValidateSubjectOwnership(request.getSubjectId(), user.getId());

        // Check overlap against active timetable entries for this user on this day
        checkTimetableOverlap(user.getId(), request.getDayOfWeek(), request.getStartTime(), request.getEndTime(), null);

        TimetableEntry entry = new TimetableEntry(
                user,
                request.getDayOfWeek(),
                request.getStartTime(),
                request.getEndTime(),
                request.getTitle().trim()
        );
        entry.setActivityType(request.getActivityType() != null ? request.getActivityType() : ActivityType.STUDY);
        entry.setSubject(subject);
        entry.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);
        entry.setActive(request.getIsActive() == null || request.getIsActive());

        TimetableEntry saved = timetableRepository.save(entry);
        return TimetableEntryResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryResponse> getTimetable(User user) {
        return timetableRepository.findByUserIdOrderByDayOfWeekAscStartTimeAsc(user.getId())
                .stream()
                .map(TimetableEntryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TimetableEntryResponse getTimetableEntryById(User user, UUID id) {
        TimetableEntry entry = requireTimetableOwnership(user, id);
        return TimetableEntryResponse.fromEntity(entry);
    }

    @Transactional
    public TimetableEntryResponse updateTimetableEntry(User user, UUID id, TimetableEntryRequest request) {
        TimetableEntry entry = requireTimetableOwnership(user, id);
        validateTimes(request.getStartTime(), request.getEndTime());
        Subject subject = resolveAndValidateSubjectOwnership(request.getSubjectId(), user.getId());

        // Check overlap excluding self
        checkTimetableOverlap(user.getId(), request.getDayOfWeek(), request.getStartTime(), request.getEndTime(), id);

        entry.setDayOfWeek(request.getDayOfWeek());
        entry.setStartTime(request.getStartTime());
        entry.setEndTime(request.getEndTime());
        entry.setTitle(request.getTitle().trim());
        entry.setActivityType(request.getActivityType() != null ? request.getActivityType() : ActivityType.STUDY);
        entry.setSubject(subject);
        entry.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);
        if (request.getIsActive() != null) {
            entry.setActive(request.getIsActive());
        }

        TimetableEntry saved = timetableRepository.save(entry);
        return TimetableEntryResponse.fromEntity(saved);
    }

    @Transactional
    public void deleteTimetableEntry(User user, UUID id) {
        TimetableEntry entry = requireTimetableOwnership(user, id);
        timetableRepository.delete(entry);
    }

    @Transactional
    public TimetableEntryResponse toggleTimetableEntry(User user, UUID id) {
        TimetableEntry entry = requireTimetableOwnership(user, id);
        boolean newActive = !entry.isActive();

        if (newActive) {
            // Verify no overlap before activating
            checkTimetableOverlap(user.getId(), entry.getDayOfWeek(), entry.getStartTime(), entry.getEndTime(), id);
        }

        entry.setActive(newActive);
        TimetableEntry saved = timetableRepository.save(entry);
        return TimetableEntryResponse.fromEntity(saved);
    }

    // =========================================================================
    // 2. DAILY SCHEDULE GENERATION & RETRIEVAL
    // =========================================================================

    @Transactional
    public DailyScheduleWithMetricsResponse getDailyScheduleForDate(User user, LocalDate date) {
        // Step 1: Idempotently generate daily entries from active timetable entries for this date
        generateDailyScheduleForDate(user, date);

        // Step 2: Retrieve all daily schedules for this date
        List<DailySchedule> schedules = dailyScheduleRepository.findByUserIdAndScheduleDateOrderByStartTimeAsc(user.getId(), date);

        // Step 3: Compute actual duration per schedule item from linked sessions
        List<DailyScheduleResponse> responseList = schedules.stream().map(s -> {
            List<StudySession> sessions = studySessionRepository.findByUserIdAndDailyScheduleId(user.getId(), s.getId());
            int actualMins = sessions.stream()
                    .filter(sess -> sess.getStatus() == com.saathi.common.enums.SessionStatus.COMPLETED)
                    .mapToInt(sess -> sess.getActualDurationSeconds() / 60)
                    .sum();
            return DailyScheduleResponse.fromEntity(s, actualMins);
        }).collect(Collectors.toList());

        // Step 4: Compute summary & adherence metrics
        DailyScheduleSummaryResponse summary = calculateDailySummary(user, date, schedules);

        return new DailyScheduleWithMetricsResponse(responseList, summary);
    }

    @Transactional
    public void generateDailyScheduleForDate(User user, LocalDate date) {
        DayOfWeek dayOfWeek = DayOfWeek.valueOf(date.getDayOfWeek().name());
        List<TimetableEntry> activeEntries = timetableRepository.findByUserIdAndDayOfWeekAndIsActiveTrueOrderByStartTimeAsc(user.getId(), dayOfWeek);

        List<DailySchedule> existingDaily = dailyScheduleRepository.findByUserIdAndScheduleDate(user.getId(), date);

        for (TimetableEntry tt : activeEntries) {
            // Check if already generated for this timetable entry
            boolean alreadyExists = existingDaily.stream()
                    .anyMatch(d -> d.getSourceTimetableEntry() != null && d.getSourceTimetableEntry().getId().equals(tt.getId()));

            if (!alreadyExists) {
                // Check if time slot is occupied by a manual entry
                boolean hasOverlap = existingDaily.stream()
                        .filter(d -> d.getStatus() != ScheduleStatus.CANCELLED)
                        .anyMatch(d -> isTimeOverlapping(tt.getStartTime(), tt.getEndTime(), d.getStartTime(), d.getEndTime()));

                if (!hasOverlap) {
                    DailySchedule daily = new DailySchedule(
                            user,
                            date,
                            tt.getStartTime(),
                            tt.getEndTime(),
                            tt.getTitle()
                    );
                    daily.setActivityType(tt.getActivityType());
                    daily.setSubject(tt.getSubject());
                    daily.setSourceTimetableEntry(tt);
                    daily.setStatus(ScheduleStatus.PLANNED);
                    daily.setNotes(tt.getNotes());
                    dailyScheduleRepository.save(daily);
                }
            }
        }
    }

    // =========================================================================
    // 3. DAILY SCHEDULE CRUD & STATE MACHINE
    // =========================================================================

    @Transactional
    public DailyScheduleResponse createDailySchedule(User user, DailyScheduleRequest request) {
        validateTimes(request.getStartTime(), request.getEndTime());
        Subject subject = resolveAndValidateSubjectOwnership(request.getSubjectId(), user.getId());
        Goal goal = resolveAndValidateGoalOwnership(request.getGoalId(), user.getId());

        // Check overlap against daily schedules on this date
        checkDailyScheduleOverlap(user.getId(), request.getScheduleDate(), request.getStartTime(), request.getEndTime(), null);

        DailySchedule schedule = new DailySchedule(
                user,
                request.getScheduleDate(),
                request.getStartTime(),
                request.getEndTime(),
                request.getTitle().trim()
        );
        schedule.setActivityType(request.getActivityType() != null ? request.getActivityType() : ActivityType.STUDY);
        schedule.setSubject(subject);
        schedule.setGoal(goal);
        schedule.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);
        schedule.setStatus(ScheduleStatus.PLANNED);

        DailySchedule saved = dailyScheduleRepository.save(schedule);
        return DailyScheduleResponse.fromEntity(saved, 0);
    }

    @Transactional(readOnly = true)
    public DailyScheduleResponse getDailyScheduleById(User user, UUID id) {
        DailySchedule schedule = requireDailyScheduleOwnership(user, id);
        List<StudySession> sessions = studySessionRepository.findByUserIdAndDailyScheduleId(user.getId(), schedule.getId());
        int actualMins = sessions.stream()
                .filter(sess -> sess.getStatus() == com.saathi.common.enums.SessionStatus.COMPLETED)
                .mapToInt(sess -> sess.getActualDurationSeconds() / 60)
                .sum();
        return DailyScheduleResponse.fromEntity(schedule, actualMins);
    }

    @Transactional
    public DailyScheduleResponse updateDailySchedule(User user, UUID id, DailyScheduleRequest request) {
        DailySchedule schedule = requireDailyScheduleOwnership(user, id);
        validateTimes(request.getStartTime(), request.getEndTime());
        Subject subject = resolveAndValidateSubjectOwnership(request.getSubjectId(), user.getId());
        Goal goal = resolveAndValidateGoalOwnership(request.getGoalId(), user.getId());

        checkDailyScheduleOverlap(user.getId(), request.getScheduleDate(), request.getStartTime(), request.getEndTime(), id);

        schedule.setScheduleDate(request.getScheduleDate());
        schedule.setStartTime(request.getStartTime());
        schedule.setEndTime(request.getEndTime());
        schedule.setTitle(request.getTitle().trim());
        schedule.setActivityType(request.getActivityType() != null ? request.getActivityType() : ActivityType.STUDY);
        schedule.setSubject(subject);
        schedule.setGoal(goal);
        schedule.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);

        DailySchedule saved = dailyScheduleRepository.save(schedule);
        return DailyScheduleResponse.fromEntity(saved, 0);
    }

    @Transactional
    public void deleteDailySchedule(User user, UUID id) {
        DailySchedule schedule = requireDailyScheduleOwnership(user, id);
        dailyScheduleRepository.delete(schedule);
    }

    @Transactional
    public DailyScheduleResponse startDailySchedule(User user, UUID id) {
        DailySchedule schedule = requireDailyScheduleOwnership(user, id);

        if (schedule.getStatus() != ScheduleStatus.PLANNED) {
            throw new IllegalStateException("Cannot start schedule entry with status: " + schedule.getStatus() + ". Only PLANNED entries can be started.");
        }

        schedule.setStatus(ScheduleStatus.IN_PROGRESS);
        DailySchedule saved = dailyScheduleRepository.save(schedule);
        return DailyScheduleResponse.fromEntity(saved, 0);
    }

    @Transactional
    public DailyScheduleResponse completeDailySchedule(User user, UUID id) {
        DailySchedule schedule = requireDailyScheduleOwnership(user, id);

        if (schedule.getStatus() == ScheduleStatus.COMPLETED) {
            throw new IllegalStateException("Schedule entry is already COMPLETED");
        }
        if (schedule.getStatus() == ScheduleStatus.SKIPPED || schedule.getStatus() == ScheduleStatus.CANCELLED) {
            throw new IllegalStateException("Cannot complete a " + schedule.getStatus() + " schedule entry");
        }

        schedule.setStatus(ScheduleStatus.COMPLETED);
        DailySchedule saved = dailyScheduleRepository.save(schedule);

        if (activityService != null) {
            activityService.recordActivity(
                    user,
                    null,
                    com.saathi.common.enums.ActivityEventType.SCHEDULE_COMPLETED,
                    "Completed scheduled study block: " + saved.getTitle(),
                    saved.getId(),
                    "DAILY_SCHEDULE",
                    null
            );
        }

        return DailyScheduleResponse.fromEntity(saved, 0);
    }

    @Transactional
    public DailyScheduleResponse skipDailySchedule(User user, UUID id) {
        DailySchedule schedule = requireDailyScheduleOwnership(user, id);

        if (schedule.getStatus() == ScheduleStatus.COMPLETED) {
            throw new IllegalStateException("Cannot skip an already COMPLETED schedule entry");
        }
        if (schedule.getStatus() == ScheduleStatus.SKIPPED) {
            throw new IllegalStateException("Schedule entry is already SKIPPED");
        }
        if (schedule.getStatus() == ScheduleStatus.CANCELLED) {
            throw new IllegalStateException("Cannot skip a CANCELLED schedule entry");
        }

        schedule.setStatus(ScheduleStatus.SKIPPED);
        DailySchedule saved = dailyScheduleRepository.save(schedule);

        if (activityService != null) {
            activityService.recordActivity(
                    user,
                    null,
                    com.saathi.common.enums.ActivityEventType.SCHEDULE_SKIPPED,
                    "Skipped scheduled block: " + saved.getTitle(),
                    saved.getId(),
                    "DAILY_SCHEDULE",
                    null
            );
        }

        return DailyScheduleResponse.fromEntity(saved, 0);
    }

    @Transactional
    public DailyScheduleResponse cancelDailySchedule(User user, UUID id) {
        DailySchedule schedule = requireDailyScheduleOwnership(user, id);

        if (schedule.getStatus() == ScheduleStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel an already COMPLETED schedule entry");
        }
        if (schedule.getStatus() == ScheduleStatus.CANCELLED) {
            throw new IllegalStateException("Schedule entry is already CANCELLED");
        }

        schedule.setStatus(ScheduleStatus.CANCELLED);
        DailySchedule saved = dailyScheduleRepository.save(schedule);
        return DailyScheduleResponse.fromEntity(saved, 0);
    }

    // =========================================================================
    // 4. PLANNED VS ACTUAL & ADHERENCE METRICS
    // =========================================================================

    @Transactional(readOnly = true)
    public DailyScheduleSummaryResponse getDailySummary(User user, LocalDate date) {
        List<DailySchedule> schedules = dailyScheduleRepository.findByUserIdAndScheduleDateOrderByStartTimeAsc(user.getId(), date);
        return calculateDailySummary(user, date, schedules);
    }

    private DailyScheduleSummaryResponse calculateDailySummary(User user, LocalDate date, List<DailySchedule> schedules) {
        int totalBlocks = schedules.size();

        List<DailySchedule> studySchedules = schedules.stream()
                .filter(s -> isStudyRelated(s.getActivityType()) && s.getStatus() != ScheduleStatus.CANCELLED)
                .collect(Collectors.toList());

        int totalStudyBlocks = studySchedules.size();
        int completedStudyBlocks = (int) studySchedules.stream().filter(s -> s.getStatus() == ScheduleStatus.COMPLETED).count();
        int skippedStudyBlocks = (int) studySchedules.stream().filter(s -> s.getStatus() == ScheduleStatus.SKIPPED).count();

        int plannedStudyDurationMinutes = studySchedules.stream()
                .mapToInt(s -> (int) Duration.between(s.getStartTime(), s.getEndTime()).toMinutes())
                .sum();

        int completedPlannedStudyDurationMinutes = studySchedules.stream()
                .filter(s -> s.getStatus() == ScheduleStatus.COMPLETED)
                .mapToInt(s -> (int) Duration.between(s.getStartTime(), s.getEndTime()).toMinutes())
                .sum();

        // Actual focus study minutes for that date
        ZoneId utc = ZoneId.of("UTC");
        Instant startOfDay = date.atStartOfDay(utc).toInstant();
        Instant endOfDay = date.plusDays(1).atStartOfDay(utc).toInstant();
        List<StudySession> completedSessions = studySessionRepository.findCompletedSessionsForDateRange(user.getId(), startOfDay, endOfDay);
        int sessionActualMinutes = completedSessions.stream().mapToInt(s -> s.getActualDurationSeconds() / 60).sum();

        // Fallback for manually completed study blocks without recorded session
        int actualStudyDurationMinutes = Math.max(sessionActualMinutes, completedPlannedStudyDurationMinutes);

        // Calculate adherence percentage
        double adherencePercentage = 0.0;
        if (plannedStudyDurationMinutes > 0) {
            double raw = ((double) completedPlannedStudyDurationMinutes / plannedStudyDurationMinutes) * 100.0;
            adherencePercentage = Math.min(100.0, Math.round(raw * 10.0) / 10.0);
        }

        return new DailyScheduleSummaryResponse(
                date,
                totalBlocks,
                plannedStudyDurationMinutes,
                actualStudyDurationMinutes,
                completedStudyBlocks,
                skippedStudyBlocks,
                totalStudyBlocks,
                adherencePercentage
        );
    }

    private boolean isStudyRelated(ActivityType type) {
        return type == ActivityType.STUDY || type == ActivityType.CLASS || type == ActivityType.ASSIGNMENT;
    }

    // =========================================================================
    // 5. VALIDATION & OWNERSHIP HELPERS
    // =========================================================================

    private void validateTimes(LocalTime start, LocalTime end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("Start time and end time are required");
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Start time must be strictly before end time (" + start + " - " + end + ")");
        }
        if (Duration.between(start, end).toMinutes() <= 0) {
            throw new IllegalArgumentException("Activity duration must be greater than zero");
        }
    }

    private void checkTimetableOverlap(UUID userId, DayOfWeek dayOfWeek, LocalTime start, LocalTime end, UUID excludeId) {
        List<TimetableEntry> entries = timetableRepository.findByUserIdAndDayOfWeekOrderByStartTimeAsc(userId, dayOfWeek);
        for (TimetableEntry e : entries) {
            if (excludeId != null && e.getId().equals(excludeId)) {
                continue;
            }
            if (e.isActive() && isTimeOverlapping(start, end, e.getStartTime(), e.getEndTime())) {
                throw new IllegalStateException("Timetable entry overlaps with an existing entry: \"" + e.getTitle() + "\" (" + e.getStartTime() + " - " + e.getEndTime() + ")");
            }
        }
    }

    private void checkDailyScheduleOverlap(UUID userId, LocalDate date, LocalTime start, LocalTime end, UUID excludeId) {
        List<DailySchedule> entries = dailyScheduleRepository.findByUserIdAndScheduleDate(userId, date);
        for (DailySchedule e : entries) {
            if (excludeId != null && e.getId().equals(excludeId)) {
                continue;
            }
            if (e.getStatus() != ScheduleStatus.CANCELLED && isTimeOverlapping(start, end, e.getStartTime(), e.getEndTime())) {
                throw new IllegalStateException("Daily schedule entry overlaps with an existing entry: \"" + e.getTitle() + "\" (" + e.getStartTime() + " - " + e.getEndTime() + ")");
            }
        }
    }

    private boolean isTimeOverlapping(LocalTime start1, LocalTime end1, LocalTime start2, LocalTime end2) {
        return start1.isBefore(end2) && start2.isBefore(end1);
    }

    private TimetableEntry requireTimetableOwnership(User user, UUID id) {
        return timetableRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Timetable entry not found or access denied"));
    }

    private DailySchedule requireDailyScheduleOwnership(User user, UUID id) {
        return dailyScheduleRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Daily schedule entry not found or access denied"));
    }

    private Subject resolveAndValidateSubjectOwnership(UUID subjectId, UUID userId) {
        if (subjectId == null) return null;
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found"));
        if (subject.getUser() == null || !subject.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Subject not found or access denied");
        }
        return subject;
    }

    private Goal resolveAndValidateGoalOwnership(UUID goalId, UUID userId) {
        if (goalId == null) return null;
        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));
        if (!goal.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Goal not found or access denied");
        }
        return goal;
    }
}
