package com.saathi.schedule.repository;

import com.saathi.common.enums.DayOfWeek;
import com.saathi.schedule.entity.TimetableEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, UUID> {

    Optional<TimetableEntry> findByIdAndUserId(UUID id, UUID userId);

    List<TimetableEntry> findByUserIdOrderByDayOfWeekAscStartTimeAsc(UUID userId);

    List<TimetableEntry> findByUserIdAndDayOfWeekOrderByStartTimeAsc(UUID userId, DayOfWeek dayOfWeek);

    List<TimetableEntry> findByUserIdAndDayOfWeekAndIsActiveTrueOrderByStartTimeAsc(UUID userId, DayOfWeek dayOfWeek);
}
