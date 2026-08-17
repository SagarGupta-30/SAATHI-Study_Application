package com.saathi.planning.service;

import com.saathi.common.enums.ActivityType;
import com.saathi.common.enums.GoalStatus;
import com.saathi.common.enums.ScheduleStatus;
import com.saathi.common.enums.SessionStatus;
import com.saathi.goal.dto.GoalResponse;
import com.saathi.goal.dto.TodayGoalsSummaryResponse;
import com.saathi.goal.entity.Goal;
import com.saathi.goal.repository.GoalRepository;
import com.saathi.goal.service.GoalService;
import com.saathi.planning.dto.DailyBriefingResponse;
import com.saathi.planning.dto.NextActivityDto;
import com.saathi.planning.dto.RescheduleDailyRequest;
import com.saathi.planning.dto.TodayPlanResponse;
import com.saathi.schedule.dto.DailyScheduleResponse;
import com.saathi.schedule.dto.DailyScheduleWithMetricsResponse;
import com.saathi.schedule.entity.DailySchedule;
import com.saathi.schedule.repository.DailyScheduleRepository;
import com.saathi.schedule.service.ScheduleService;
import com.saathi.session.dto.StudySessionResponse;
import com.saathi.session.entity.StudySession;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.user.entity.User;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DailyPlanningService {

    private final ScheduleService scheduleService;
    private final DailyScheduleRepository dailyScheduleRepository;
    private final GoalService goalService;
    private final GoalRepository goalRepository;
    private final StudySessionRepository studySessionRepository;

    public DailyPlanningService(
            ScheduleService scheduleService,
            DailyScheduleRepository dailyScheduleRepository,
            GoalService goalService,
            GoalRepository goalRepository,
            StudySessionRepository studySessionRepository) {
        this.scheduleService = scheduleService;
        this.dailyScheduleRepository = dailyScheduleRepository;
        this.goalService = goalService;
        this.goalRepository = goalRepository;
        this.studySessionRepository = studySessionRepository;
    }

    @Transactional
    public TodayPlanResponse getTodayPlan(User user, LocalDate date) {
        ZoneId zone = getUserZoneId(user);
        if (date == null) {
            date = LocalDate.now(zone);
        }

        // 1. Ensure daily schedule is generated from timetable
        scheduleService.generateDailyScheduleForDate(user, date);

        // 2. Fetch daily schedule metrics and responses
        DailyScheduleWithMetricsResponse scheduleMetrics = scheduleService.getDailyScheduleForDate(user, date);
        List<DailyScheduleResponse> allSchedules = scheduleMetrics.getSchedules();

        // 3. Fetch active study session if any
        Optional<StudySession> activeOpt = studySessionRepository.findFirstByUserIdAndStatusIn(
                user.getId(), List.of(SessionStatus.RUNNING, SessionStatus.PAUSED));
        StudySessionResponse activeSessionDto = activeOpt.map(StudySessionResponse::fromEntity).orElse(null);

        // 4. Fetch today's goals
        TodayGoalsSummaryResponse goalsSummary = goalService.getTodayGoals(user);
        List<GoalResponse> todayGoals = goalsSummary.getGoals();

        // 5. Current local time
        LocalTime localTime = LocalTime.now(zone).truncatedTo(ChronoUnit.MINUTES);

        // 6. Calculate Next Activity by Priority Hierarchy
        NextActivityDto nextActivity = determineNextActivity(user, date, allSchedules, activeOpt.orElse(null), todayGoals, localTime, zone);

        // 7. Calculate metrics
        int plannedStudyMinutes = scheduleMetrics.getSummary().getPlannedStudyDurationMinutes();
        int completedStudyMinutes = scheduleMetrics.getSummary().getActualStudyDurationMinutes();
        int remainingPlannedStudyMinutes = Math.max(0, plannedStudyMinutes - completedStudyMinutes);
        int adherencePercentage = (int) Math.round(scheduleMetrics.getSummary().getAdherencePercentage());

        int missedCount = (int) allSchedules.stream()
                .filter(s -> s.getStatus() == ScheduleStatus.SKIPPED || (s.getStatus() == ScheduleStatus.PLANNED && s.getEndTime().isBefore(localTime)))
                .count();

        List<DailyScheduleResponse> upcomingStudyBlocks = allSchedules.stream()
                .filter(s -> s.getActivityType() == ActivityType.STUDY || s.getActivityType() == ActivityType.CLASS || s.getActivityType() == ActivityType.ASSIGNMENT)
                .collect(Collectors.toList());

        return new TodayPlanResponse(
                date,
                nextActivity,
                upcomingStudyBlocks,
                todayGoals,
                plannedStudyMinutes,
                completedStudyMinutes,
                remainingPlannedStudyMinutes,
                adherencePercentage,
                missedCount,
                activeSessionDto
        );
    }

    @Transactional
    public DailyBriefingResponse getTodaySummary(User user, LocalDate date) {
        TodayPlanResponse plan = getTodayPlan(user, date);

        int totalGoals = plan.getTodayGoals().size();
        int completedGoals = (int) plan.getTodayGoals().stream().filter(g -> g.getStatus() == GoalStatus.COMPLETED).count();

        String nextTitle = plan.getNextActivity() != null ? plan.getNextActivity().getTitle() : "No Activity";
        String nextTime = plan.getNextActivity() != null && plan.getNextActivity().getStartTime() != null
                ? plan.getNextActivity().getStartTime().toString()
                : "—";
        String nextAction = plan.getNextActivity() != null ? plan.getNextActivity().getActionType() : "NONE";

        return new DailyBriefingResponse(
                plan.getDate(),
                plan.getPlannedStudyMinutes(),
                plan.getCompletedStudyMinutes(),
                plan.getRemainingPlannedStudyMinutes(),
                totalGoals,
                completedGoals,
                nextTitle,
                nextTime,
                nextAction,
                plan.getAdherencePercentage()
        );
    }

    @Transactional
    public DailyScheduleResponse rescheduleDailySchedule(User user, UUID id, RescheduleDailyRequest request) {
        DailySchedule schedule = dailyScheduleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Daily schedule entry not found"));

        if (!schedule.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You are not authorized to reschedule this entry");
        }

        if (request.getStartTime().isAfter(request.getEndTime()) || request.getStartTime().equals(request.getEndTime())) {
            throw new IllegalArgumentException("Start time must be before end time");
        }

        LocalDate targetDate = request.getScheduleDate() != null ? request.getScheduleDate() : schedule.getScheduleDate();

        // Verify overlap against other daily schedules on targetDate (excluding this entry)
        List<DailySchedule> existing = dailyScheduleRepository.findByUserIdAndScheduleDate(user.getId(), targetDate);
        boolean overlap = existing.stream()
                .filter(d -> !d.getId().equals(id) && d.getStatus() != ScheduleStatus.CANCELLED)
                .anyMatch(d -> isTimeOverlapping(request.getStartTime(), request.getEndTime(), d.getStartTime(), d.getEndTime()));

        if (overlap) {
            throw new IllegalArgumentException("Rescheduled time slot overlaps with another scheduled block on " + targetDate);
        }

        schedule.setScheduleDate(targetDate);
        schedule.setStartTime(request.getStartTime());
        schedule.setEndTime(request.getEndTime());

        DailySchedule saved = dailyScheduleRepository.save(schedule);
        return DailyScheduleResponse.fromEntity(saved, 0);
    }

    private NextActivityDto determineNextActivity(
            User user,
            LocalDate date,
            List<DailyScheduleResponse> allSchedules,
            StudySession activeSession,
            List<GoalResponse> todayGoals,
            LocalTime localTime,
            ZoneId zone) {

        // Priority 1: In-Progress schedule entry
        Optional<DailyScheduleResponse> inProgressSchedule = allSchedules.stream()
                .filter(s -> s.getStatus() == ScheduleStatus.IN_PROGRESS)
                .findFirst();

        if (inProgressSchedule.isPresent()) {
            DailyScheduleResponse s = inProgressSchedule.get();
            int duration = (int) Duration.between(s.getStartTime(), s.getEndTime()).toMinutes();
            return new NextActivityDto(
                    "CURRENT_STUDY",
                    s.getTitle(),
                    s.getSubject() != null ? s.getSubject().getName() : null,
                    s.getSubject() != null ? s.getSubject().getColorCode() : null,
                    s.getStartTime(),
                    s.getEndTime(),
                    duration,
                    s.getId(),
                    "OPEN_FOCUS",
                    "Schedule block currently in progress"
            );
        }

        // Priority 2: Active focus session
        if (activeSession != null) {
            String subName = activeSession.getSubject() != null ? activeSession.getSubject().getName() : "Focus";
            String color = activeSession.getSubject() != null ? activeSession.getSubject().getColorCode() : "#4F46E5";
            int duration = activeSession.getPlannedDurationSeconds() / 60;
            return new NextActivityDto(
                    "CURRENT_STUDY",
                    subName + " Focus Session",
                    subName,
                    color,
                    null,
                    null,
                    duration,
                    activeSession.getId(),
                    "OPEN_FOCUS",
                    "Active study session running"
            );
        }

        // Priority 3: Next upcoming study/class/assignment block for today (starting >= localTime - 15m or ending > localTime)
        Optional<DailyScheduleResponse> upcomingStudy = allSchedules.stream()
                .filter(s -> s.getStatus() == ScheduleStatus.PLANNED &&
                        (s.getActivityType() == ActivityType.STUDY || s.getActivityType() == ActivityType.CLASS || s.getActivityType() == ActivityType.ASSIGNMENT) &&
                        s.getEndTime().isAfter(localTime))
                .findFirst();

        if (upcomingStudy.isPresent()) {
            DailyScheduleResponse s = upcomingStudy.get();
            LocalTime start = s.getStartTime();
            LocalTime end = s.getEndTime();
            int duration = (int) Duration.between(start, end).toMinutes();

            int diffMins = (int) Duration.between(localTime, start).toMinutes();
            String reason;
            if (diffMins <= 0) {
                reason = "Starts now";
            } else if (diffMins == 1) {
                reason = "Starts in 1 minute";
            } else {
                reason = "Starts in " + diffMins + " minutes";
            }

            return new NextActivityDto(
                    "UPCOMING_STUDY",
                    s.getTitle(),
                    s.getSubject() != null ? s.getSubject().getName() : null,
                    s.getSubject() != null ? s.getSubject().getColorCode() : null,
                    start,
                    end,
                    duration,
                    s.getId(),
                    "START_FOCUS",
                    reason
            );
        }

        // Priority 4: Overdue Goal requiring urgent attention
        Instant todayStart = date.atStartOfDay(zone).toInstant();
        List<GoalStatus> activeGoalStatuses = List.of(GoalStatus.TODO, GoalStatus.IN_PROGRESS);
        List<Goal> overdueGoals = goalRepository.findByUserIdAndStatusInOrderByPriorityAscCreatedAtDesc(user.getId(), activeGoalStatuses);
        Optional<Goal> overdueGoal = overdueGoals.stream()
                .filter(g -> g.getTargetDate() != null && g.getTargetDate().isBefore(todayStart))
                .findFirst();

        if (overdueGoal.isPresent()) {
            Goal g = overdueGoal.get();
            return new NextActivityDto(
                    "OVERDUE_GOAL",
                    g.getTitle(),
                    g.getSubject() != null ? g.getSubject().getName() : null,
                    g.getSubject() != null ? g.getSubject().getColorCode() : null,
                    null,
                    null,
                    0,
                    g.getId(),
                    "OPEN_GOALS",
                    "Overdue goal requiring attention"
            );
        }

        // Priority 5: Next non-study schedule block (e.g. personal / routine)
        Optional<DailyScheduleResponse> upcomingGeneral = allSchedules.stream()
                .filter(s -> s.getStatus() == ScheduleStatus.PLANNED && s.getEndTime().isAfter(localTime))
                .findFirst();

        if (upcomingGeneral.isPresent()) {
            DailyScheduleResponse s = upcomingGeneral.get();
            LocalTime start = s.getStartTime();
            LocalTime end = s.getEndTime();
            int duration = (int) Duration.between(start, end).toMinutes();

            return new NextActivityDto(
                    "UPCOMING_ACTIVITY",
                    s.getTitle(),
                    null,
                    null,
                    start,
                    end,
                    duration,
                    s.getId(),
                    "NONE",
                    "Upcoming scheduled activity"
            );
        }

        // Priority 6: All study completed vs No schedule
        boolean hasStudyPlannedToday = allSchedules.stream()
                .anyMatch(s -> s.getActivityType() == ActivityType.STUDY || s.getActivityType() == ActivityType.CLASS);

        if (hasStudyPlannedToday) {
            return new NextActivityDto(
                    "COMPLETED_ALL",
                    "All Planned Study Completed",
                    null,
                    null,
                    null,
                    null,
                    0,
                    null,
                    "NONE",
                    "You've completed all scheduled study blocks for today!"
            );
        }

        return new NextActivityDto(
                "NO_SCHEDULE",
                "No Study Blocks Planned",
                null,
                null,
                null,
                null,
                0,
                null,
                "PLAN_SCHEDULE",
                "Plan your study schedule to stay focused and productive."
        );
    }

    private boolean isTimeOverlapping(LocalTime start1, LocalTime end1, LocalTime start2, LocalTime end2) {
        return start1.isBefore(end2) && end1.isAfter(start2);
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
}
