package com.saathi.reminder.service;

import com.saathi.analytics.entity.StudyStreak;
import com.saathi.analytics.repository.StudyStreakRepository;
import com.saathi.common.enums.ActivityType;
import com.saathi.common.enums.GoalStatus;
import com.saathi.common.enums.NotificationType;
import com.saathi.common.enums.ScheduleStatus;
import com.saathi.goal.entity.Goal;
import com.saathi.goal.repository.GoalRepository;
import com.saathi.notification.service.NotificationService;
import com.saathi.reminder.dto.ReminderPreferencesDto;
import com.saathi.reminder.dto.ReminderPreferencesUpdateRequest;
import com.saathi.reminder.entity.UserReminderPreferences;
import com.saathi.reminder.repository.UserReminderPreferencesRepository;
import com.saathi.schedule.entity.DailySchedule;
import com.saathi.schedule.repository.DailyScheduleRepository;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.user.entity.User;
import com.saathi.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

    private final UserReminderPreferencesRepository reminderPreferencesRepository;
    private final UserRepository userRepository;
    private final DailyScheduleRepository dailyScheduleRepository;
    private final GoalRepository goalRepository;
    private final StudyStreakRepository studyStreakRepository;
    private final StudySessionRepository studySessionRepository;
    private final NotificationService notificationService;

    public ReminderService(
            UserReminderPreferencesRepository reminderPreferencesRepository,
            UserRepository userRepository,
            DailyScheduleRepository dailyScheduleRepository,
            GoalRepository goalRepository,
            StudyStreakRepository studyStreakRepository,
            StudySessionRepository studySessionRepository,
            NotificationService notificationService) {
        this.reminderPreferencesRepository = reminderPreferencesRepository;
        this.userRepository = userRepository;
        this.dailyScheduleRepository = dailyScheduleRepository;
        this.goalRepository = goalRepository;
        this.studyStreakRepository = studyStreakRepository;
        this.studySessionRepository = studySessionRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public UserReminderPreferences getOrCreatePreferences(User user) {
        return reminderPreferencesRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserReminderPreferences prefs = new UserReminderPreferences(user);
                    return reminderPreferencesRepository.save(prefs);
                });
    }

    @Transactional(readOnly = true)
    public ReminderPreferencesDto getPreferencesDto(User user) {
        UserReminderPreferences prefs = getOrCreatePreferences(user);
        return ReminderPreferencesDto.fromEntity(prefs);
    }

    @Transactional
    public ReminderPreferencesDto updatePreferences(User user, ReminderPreferencesUpdateRequest req) {
        UserReminderPreferences prefs = getOrCreatePreferences(user);

        if (req.getScheduleRemindersEnabled() != null) {
            prefs.setScheduleRemindersEnabled(req.getScheduleRemindersEnabled());
        }
        if (req.getGoalRemindersEnabled() != null) {
            prefs.setGoalRemindersEnabled(req.getGoalRemindersEnabled());
        }
        if (req.getDailySummaryEnabled() != null) {
            prefs.setDailySummaryEnabled(req.getDailySummaryEnabled());
        }
        if (req.getStreakRemindersEnabled() != null) {
            prefs.setStreakRemindersEnabled(req.getStreakRemindersEnabled());
        }
        if (req.getQuietHoursEnabled() != null) {
            prefs.setQuietHoursEnabled(req.getQuietHoursEnabled());
        }
        if (req.getQuietHoursStart() != null) {
            prefs.setQuietHoursStart(req.getQuietHoursStart());
        }
        if (req.getQuietHoursEnd() != null) {
            prefs.setQuietHoursEnd(req.getQuietHoursEnd());
        }

        UserReminderPreferences saved = reminderPreferencesRepository.save(prefs);
        return ReminderPreferencesDto.fromEntity(saved);
    }

    public boolean isQuietHours(UserReminderPreferences prefs, LocalTime time) {
        if (!prefs.isQuietHoursEnabled()) {
            return false;
        }

        LocalTime start = prefs.getQuietHoursStart();
        LocalTime end = prefs.getQuietHoursEnd();

        if (start.equals(end)) {
            return false;
        }

        if (start.isBefore(end)) {
            return !time.isBefore(start) && time.isBefore(end);
        } else {
            // Wraps over midnight (e.g. 22:00 to 07:00)
            return !time.isBefore(start) || time.isBefore(end);
        }
    }

    @Transactional
    public int evaluateAndSendReminders(Instant evaluationInstant) {
        List<User> users = userRepository.findAll();
        int reminderCount = 0;

        for (User user : users) {
            try {
                reminderCount += evaluateUserReminders(user, evaluationInstant);
            } catch (Exception e) {
                log.warn("Error evaluating reminders for user {}: {}", user.getId(), e.getMessage());
            }
        }

        return reminderCount;
    }

    @Transactional
    public int evaluateUserReminders(User user, Instant evaluationInstant) {
        ZoneId zone = getUserZoneId(user);
        ZonedDateTime userNow = evaluationInstant.atZone(zone);
        LocalDate today = userNow.toLocalDate();
        LocalTime localTime = userNow.toLocalTime().truncatedTo(ChronoUnit.MINUTES);

        UserReminderPreferences prefs = getOrCreatePreferences(user);
        boolean inQuietHours = isQuietHours(prefs, localTime);

        int sent = 0;

        // 1. Upcoming Schedule Reminders (15m before start)
        if (prefs.isScheduleRemindersEnabled() && !inQuietHours) {
            sent += evaluateUpcomingScheduleReminders(user, today, localTime);
        }

        // 2. Schedule Starting Reminders (at start time)
        if (prefs.isScheduleRemindersEnabled() && !inQuietHours) {
            sent += evaluateScheduleStartingReminders(user, today, localTime);
        }

        // 3. Missed Schedule Detection (after block end time)
        if (prefs.isScheduleRemindersEnabled() && !inQuietHours) {
            sent += evaluateMissedScheduleReminders(user, today, localTime);
        }

        // 4. Goal Due Soon Reminders (24h before target date)
        if (prefs.isGoalRemindersEnabled() && !inQuietHours) {
            sent += evaluateGoalDueSoonReminders(user, today, zone);
        }

        // 5. Overdue Goal Reminders
        if (prefs.isGoalRemindersEnabled() && !inQuietHours) {
            sent += evaluateGoalOverdueReminders(user, today, zone);
        }

        // 6. Daily Plan Summary (Morning Briefing between 08:00 and 12:00)
        if (prefs.isDailySummaryEnabled() && !inQuietHours && localTime.getHour() >= 8 && localTime.getHour() < 12) {
            sent += evaluateDailyPlanSummary(user, today);
        }

        // 7. Study Streak Reminders (Evening at or after 19:00)
        if (prefs.isStreakRemindersEnabled() && !inQuietHours && localTime.getHour() >= 19) {
            sent += evaluateStreakReminder(user, today, zone);
        }

        return sent;
    }

    private int evaluateUpcomingScheduleReminders(User user, LocalDate today, LocalTime localTime) {
        int count = 0;
        List<DailySchedule> schedules = dailyScheduleRepository.findByUserIdAndScheduleDate(user.getId(), today);

        for (DailySchedule s : schedules) {
            if (s.getStatus() != ScheduleStatus.PLANNED) continue;
            if (s.getActivityType() != ActivityType.STUDY && s.getActivityType() != ActivityType.CLASS && s.getActivityType() != ActivityType.ASSIGNMENT) {
                continue;
            }

            LocalTime reminderTime = s.getStartTime().minusMinutes(15);
            if (!localTime.isBefore(reminderTime) && localTime.isBefore(s.getStartTime())) {
                String key = "REMINDER:SCHEDULE_UPCOMING:" + s.getId() + ":" + today + "T" + s.getStartTime();
                String subjectName = s.getSubject() != null ? " (" + s.getSubject().getName() + ")" : "";
                var res = notificationService.createNotification(
                        user,
                        null,
                        NotificationType.SCHEDULE_UPCOMING,
                        s.getTitle() + " starts in 15 minutes",
                        "Your scheduled " + s.getActivityType().name().toLowerCase() + " block \"" + s.getTitle() + "\"" + subjectName + " starts soon.",
                        s.getId(),
                        "DAILY_SCHEDULE",
                        key
                );
                if (res != null) count++;
            }
        }
        return count;
    }

    private int evaluateScheduleStartingReminders(User user, LocalDate today, LocalTime localTime) {
        int count = 0;
        List<DailySchedule> schedules = dailyScheduleRepository.findByUserIdAndScheduleDate(user.getId(), today);

        for (DailySchedule s : schedules) {
            if (s.getStatus() != ScheduleStatus.PLANNED) continue;
            if (s.getActivityType() != ActivityType.STUDY && s.getActivityType() != ActivityType.CLASS && s.getActivityType() != ActivityType.ASSIGNMENT) {
                continue;
            }

            if (!localTime.isBefore(s.getStartTime()) && localTime.isBefore(s.getEndTime())) {
                String key = "REMINDER:SCHEDULE_STARTING:" + s.getId() + ":" + today + "T" + s.getStartTime();
                var res = notificationService.createNotification(
                        user,
                        null,
                        NotificationType.SCHEDULE_STARTING,
                        s.getTitle() + " is starting now",
                        "Your planned " + s.getTitle() + " block has started. Tap to begin focusing!",
                        s.getId(),
                        "DAILY_SCHEDULE",
                        key
                );
                if (res != null) count++;
            }
        }
        return count;
    }

    private int evaluateMissedScheduleReminders(User user, LocalDate today, LocalTime localTime) {
        int count = 0;
        List<DailySchedule> schedules = dailyScheduleRepository.findByUserIdAndScheduleDate(user.getId(), today);

        for (DailySchedule s : schedules) {
            if (s.getStatus() == ScheduleStatus.PLANNED && !localTime.isBefore(s.getEndTime())) {
                if (s.getActivityType() == ActivityType.STUDY || s.getActivityType() == ActivityType.CLASS || s.getActivityType() == ActivityType.ASSIGNMENT) {
                    String key = "REMINDER:SCHEDULE_MISSED:" + s.getId() + ":" + today;
                    var res = notificationService.createNotification(
                            user,
                            null,
                            NotificationType.SCHEDULE_MISSED,
                            "Missed Study Block: " + s.getTitle(),
                            "You missed your planned " + s.getTitle() + " block. You can reschedule or complete it later.",
                            s.getId(),
                            "DAILY_SCHEDULE",
                            key
                    );
                    if (res != null) count++;
                }
            }
        }
        return count;
    }

    private int evaluateGoalDueSoonReminders(User user, LocalDate today, ZoneId zone) {
        int count = 0;
        List<GoalStatus> activeStatuses = List.of(GoalStatus.TODO, GoalStatus.IN_PROGRESS);
        List<Goal> activeGoals = goalRepository.findByUserIdAndStatusInOrderByPriorityAscCreatedAtDesc(user.getId(), activeStatuses);

        for (Goal g : activeGoals) {
            if (g.getTargetDate() == null) continue;
            LocalDate goalDate = g.getTargetDate().atZone(zone).toLocalDate();

            if (goalDate.equals(today.plusDays(1))) {
                String key = "REMINDER:GOAL_DUE_SOON:" + g.getId() + ":" + goalDate;
                var res = notificationService.createNotification(
                        user,
                        null,
                        NotificationType.GOAL_DUE_SOON,
                        "Goal Due Soon: " + g.getTitle(),
                        "Your goal \"" + g.getTitle() + "\" is due tomorrow. Stay on track!",
                        g.getId(),
                        "GOAL",
                        key
                );
                if (res != null) count++;
            }
        }
        return count;
    }

    private int evaluateGoalOverdueReminders(User user, LocalDate today, ZoneId zone) {
        int count = 0;
        List<GoalStatus> activeStatuses = List.of(GoalStatus.TODO, GoalStatus.IN_PROGRESS);
        List<Goal> activeGoals = goalRepository.findByUserIdAndStatusInOrderByPriorityAscCreatedAtDesc(user.getId(), activeStatuses);

        Instant todayStart = today.atStartOfDay(zone).toInstant();

        for (Goal g : activeGoals) {
            if (g.getTargetDate() == null) continue;
            if (g.getTargetDate().isBefore(todayStart)) {
                String key = "REMINDER:GOAL_OVERDUE:" + g.getId();
                var res = notificationService.createNotification(
                        user,
                        null,
                        NotificationType.GOAL_OVERDUE,
                        "Goal Overdue: " + g.getTitle(),
                        "Your goal \"" + g.getTitle() + "\" has passed its target deadline. Review your progress when ready.",
                        g.getId(),
                        "GOAL",
                        key
                );
                if (res != null) count++;
            }
        }
        return count;
    }

    private int evaluateDailyPlanSummary(User user, LocalDate today) {
        String key = "REMINDER:DAILY_PLAN_SUMMARY:" + user.getId() + ":" + today;
        List<DailySchedule> schedules = dailyScheduleRepository.findByUserIdAndScheduleDate(user.getId(), today);

        int totalMins = schedules.stream()
                .filter(s -> s.getStatus() != ScheduleStatus.CANCELLED)
                .mapToInt(s -> (int) Duration.between(s.getStartTime(), s.getEndTime()).toMinutes())
                .sum();

        long studyBlocks = schedules.stream()
                .filter(s -> s.getStatus() != ScheduleStatus.CANCELLED && (s.getActivityType() == ActivityType.STUDY || s.getActivityType() == ActivityType.CLASS))
                .count();

        if (studyBlocks > 0) {
            var res = notificationService.createNotification(
                    user,
                    null,
                    NotificationType.DAILY_PLAN_SUMMARY,
                    "Today's Study Plan",
                    "You have " + studyBlocks + " scheduled study block" + (studyBlocks != 1 ? "s" : "") + " totaling " + (totalMins / 60 > 0 ? (totalMins / 60) + "h " : "") + (totalMins % 60) + "m planned today.",
                    null,
                    "PLANNING",
                    key
            );
            return res != null ? 1 : 0;
        }
        return 0;
    }

    private int evaluateStreakReminder(User user, LocalDate today, ZoneId zone) {
        Optional<StudyStreak> streakOpt = studyStreakRepository.findByUserId(user.getId());
        if (streakOpt.isEmpty() || streakOpt.get().getCurrentStreakDays() <= 0) {
            return 0;
        }

        int streakDays = streakOpt.get().getCurrentStreakDays();
        Instant dayStart = today.atStartOfDay(zone).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant();

        int todayStudySecs = studySessionRepository.sumActualDurationByUserIdAndCompletedAtBetween(user.getId(), dayStart, dayEnd);
        if (todayStudySecs > 0) {
            return 0; // Already studied today
        }

        String key = "REMINDER:STUDY_STREAK:" + user.getId() + ":" + today;
        var res = notificationService.createNotification(
                user,
                null,
                NotificationType.STUDY_STREAK,
                "Keep Your " + streakDays + "-Day Streak Alive!",
                "You have an active " + streakDays + "-day study streak. Complete a focus session before midnight to keep it going.",
                null,
                "STREAK",
                key
        );
        return res != null ? 1 : 0;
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
