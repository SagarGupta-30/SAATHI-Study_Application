package com.saathi.goal.repository;

import com.saathi.common.enums.GoalPriority;
import com.saathi.common.enums.GoalStatus;
import com.saathi.common.enums.GoalType;
import com.saathi.goal.entity.Goal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GoalRepository extends JpaRepository<Goal, UUID> {

    // ─── Basic lookup ──────────────────────────────────────────────────────────
    Optional<Goal> findByIdAndUserId(UUID id, UUID userId);

    // ─── Paginated list with optional filters ─────────────────────────────────
    Page<Goal> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<Goal> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, GoalStatus status, Pageable pageable);

    Page<Goal> findByUserIdAndGoalTypeOrderByCreatedAtDesc(UUID userId, GoalType goalType, Pageable pageable);

    Page<Goal> findByUserIdAndPriorityOrderByCreatedAtDesc(UUID userId, GoalPriority priority, Pageable pageable);

    Page<Goal> findByUserIdAndSubjectIdOrderByCreatedAtDesc(UUID userId, UUID subjectId, Pageable pageable);

    @Query("""
        SELECT g FROM Goal g
        WHERE g.user.id = :userId
          AND (:status IS NULL OR g.status = :status)
          AND (:goalType IS NULL OR g.goalType = :goalType)
          AND (:priority IS NULL OR g.priority = :priority)
          AND (:subjectId IS NULL OR g.subject.id = :subjectId)
          AND (:fromDate IS NULL OR g.targetDate >= :fromDate)
          AND (:toDate IS NULL OR g.targetDate <= :toDate)
        ORDER BY
          CASE g.priority WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 ELSE 3 END,
          g.targetDate ASC NULLS LAST,
          g.createdAt DESC
        """)
    Page<Goal> findByUserIdWithFilters(
            @Param("userId") UUID userId,
            @Param("status") GoalStatus status,
            @Param("goalType") GoalType goalType,
            @Param("priority") GoalPriority priority,
            @Param("subjectId") UUID subjectId,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable
    );

    // ─── Today's Goals ─────────────────────────────────────────────────────────
    @Query("""
        SELECT g FROM Goal g
        WHERE g.user.id = :userId
          AND g.status NOT IN ('COMPLETED', 'CANCELLED')
          AND (
            g.goalType = 'DAILY'
            OR g.goalType = 'WEEKLY'
            OR (g.targetDate >= :startOfDay AND g.targetDate < :endOfDay)
          )
        ORDER BY
          CASE g.priority WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 ELSE 3 END,
          g.targetDate ASC NULLS LAST
        """)
    List<Goal> findTodaysGoals(
            @Param("userId") UUID userId,
            @Param("startOfDay") Instant startOfDay,
            @Param("endOfDay") Instant endOfDay
    );

    // ─── Dashboard Metric Counts ───────────────────────────────────────────────
    long countByUserIdAndStatus(UUID userId, GoalStatus status);

    @Query("""
        SELECT COUNT(g) FROM Goal g
        WHERE g.user.id = :userId
          AND g.status NOT IN ('COMPLETED', 'CANCELLED')
          AND g.targetDate IS NOT NULL
          AND g.targetDate < :now
        """)
    long countOverdueGoals(@Param("userId") UUID userId, @Param("now") Instant now);

    // ─── For non-paginated active goals (e.g. goal selector in focus form) ─────
    List<Goal> findByUserIdAndStatusInOrderByPriorityAscCreatedAtDesc(UUID userId, List<GoalStatus> statuses);
}
