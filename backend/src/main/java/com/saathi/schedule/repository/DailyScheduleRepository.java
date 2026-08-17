package com.saathi.schedule.repository;

import com.saathi.common.enums.ScheduleStatus;
import com.saathi.schedule.entity.DailySchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DailyScheduleRepository extends JpaRepository<DailySchedule, UUID> {

    Optional<DailySchedule> findByIdAndUserId(UUID id, UUID userId);

    List<DailySchedule> findByUserIdAndScheduleDate(UUID userId, LocalDate scheduleDate);

    List<DailySchedule> findByUserIdAndScheduleDateOrderByStartTimeAsc(UUID userId, LocalDate scheduleDate);

    List<DailySchedule> findByUserIdAndScheduleDateBetweenOrderByScheduleDateAscStartTimeAsc(UUID userId, LocalDate startDate, LocalDate endDate);

    Optional<DailySchedule> findByUserIdAndScheduleDateAndSourceTimetableEntryId(UUID userId, LocalDate scheduleDate, UUID sourceTimetableEntryId);

    long countByUserIdAndScheduleDateAndStatus(UUID userId, LocalDate scheduleDate, ScheduleStatus status);
}
