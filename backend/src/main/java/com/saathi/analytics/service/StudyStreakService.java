package com.saathi.analytics.service;

import com.saathi.analytics.dto.StreakResponse;
import com.saathi.analytics.entity.StudyStreak;
import com.saathi.analytics.repository.StudyStreakRepository;
import com.saathi.session.entity.StudySession;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;

@Service
public class StudyStreakService {

    private final StudyStreakRepository studyStreakRepository;
    private final StudySessionRepository studySessionRepository;

    public StudyStreakService(
            StudyStreakRepository studyStreakRepository,
            StudySessionRepository studySessionRepository) {
        this.studyStreakRepository = studyStreakRepository;
        this.studySessionRepository = studySessionRepository;
    }

    @Transactional
    public StreakResponse calculateAndSaveStreak(User user) {
        ZoneId zone = getUserZoneId(user);
        LocalDate today = LocalDate.now(zone);
        LocalDate yesterday = today.minusDays(1);

        List<StudySession> qualifyingSessions = studySessionRepository.findAllQualifyingStudySessions(user.getId());

        // Extract distinct calendar dates in user's timezone
        TreeSet<LocalDate> studyDates = new TreeSet<>();
        for (StudySession s : qualifyingSessions) {
            if (s.getActualDurationSeconds() > 0 || "COMPLETED".equals(s.getStatus().name())) {
                LocalDate date = (s.getStartedAt() != null ? s.getStartedAt() : s.getCreatedAt()).atZone(zone).toLocalDate();
                studyDates.add(date);
            }
        }

        if (studyDates.isEmpty()) {
            StudyStreak streak = studyStreakRepository.findByUserId(user.getId())
                    .orElseGet(() -> new StudyStreak(user));
            streak.setCurrentStreakDays(0);
            streak.setLongestStreakDays(0);
            streak.setLastStudyDate(null);
            studyStreakRepository.save(streak);

            return new StreakResponse(0, 0, null, false, 0);
        }

        LocalDate lastStudyDate = studyDates.last();
        boolean isActiveToday = lastStudyDate.equals(today);

        // 1. Calculate Current Streak
        int currentStreak = 0;
        if (lastStudyDate.equals(today) || lastStudyDate.equals(yesterday)) {
            LocalDate cursor = lastStudyDate;
            while (studyDates.contains(cursor)) {
                currentStreak++;
                cursor = cursor.minusDays(1);
            }
        }

        // 2. Calculate Longest Streak in history
        int longestStreak = 0;
        int currentRun = 0;
        LocalDate previousDate = null;

        for (LocalDate date : studyDates) {
            if (previousDate == null || date.equals(previousDate.plusDays(1))) {
                currentRun++;
            } else {
                currentRun = 1;
            }
            if (currentRun > longestStreak) {
                longestStreak = currentRun;
            }
            previousDate = date;
        }

        longestStreak = Math.max(longestStreak, currentStreak);

        // 3. Persist to StudyStreak table
        StudyStreak streak = studyStreakRepository.findByUserId(user.getId())
                .orElseGet(() -> new StudyStreak(user));
        streak.setCurrentStreakDays(currentStreak);
        streak.setLongestStreakDays(longestStreak);
        streak.setLastStudyDate(lastStudyDate);
        studyStreakRepository.save(streak);

        return new StreakResponse(
                currentStreak,
                longestStreak,
                lastStudyDate.toString(),
                isActiveToday,
                studyDates.size()
        );
    }

    @Transactional(readOnly = true)
    public StreakResponse getStreak(User user) {
        return calculateAndSaveStreak(user);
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
