package com.saathi.goal.service;

import com.saathi.common.enums.GoalPriority;
import com.saathi.common.enums.GoalStatus;
import com.saathi.common.enums.GoalType;
import com.saathi.goal.dto.*;
import com.saathi.goal.entity.Goal;
import com.saathi.goal.repository.GoalRepository;
import com.saathi.subject.entity.Subject;
import com.saathi.subject.repository.SubjectRepository;
import com.saathi.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final SubjectRepository subjectRepository;
    private final com.saathi.activity.service.ActivityService activityService;

    public GoalService(
            GoalRepository goalRepository,
            SubjectRepository subjectRepository,
            com.saathi.activity.service.ActivityService activityService) {
        this.goalRepository = goalRepository;
        this.subjectRepository = subjectRepository;
        this.activityService = activityService;
    }

    // ─── Create ───────────────────────────────────────────────────────────────

    @Transactional
    public GoalResponse createGoal(User user, CreateGoalRequest request) {
        // Validate title
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Goal title is required");
        }

        Subject subject = resolveAndValidateSubjectOwnership(request.getSubjectId(), user.getId());

        Goal goal = new Goal();
        goal.setUser(user);
        goal.setTitle(request.getTitle().trim());
        goal.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        goal.setSubject(subject);
        goal.setGoalType(request.getGoalType() != null ? request.getGoalType() : GoalType.PERSONAL);
        goal.setPriority(request.getPriority() != null ? request.getPriority() : GoalPriority.MEDIUM);
        goal.setTargetDate(request.getTargetDate());
        goal.setStatus(GoalStatus.TODO);

        // Validate target date not in the past (warn only — we still allow it)
        Goal saved = goalRepository.save(goal);
        return GoalResponse.fromEntity(saved);
    }

    // ─── Read ────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<GoalResponse> listGoals(
            User user,
            GoalStatus status,
            GoalType goalType,
            GoalPriority priority,
            UUID subjectId,
            Instant fromDate,
            Instant toDate,
            Pageable pageable) {

        return goalRepository.findByUserIdWithFilters(
                user.getId(), status, goalType, priority, subjectId, fromDate, toDate, pageable
        ).map(GoalResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public GoalResponse getGoalById(User user, UUID goalId) {
        Goal goal = requireGoalOwnership(user, goalId);
        return GoalResponse.fromEntity(goal);
    }

    @Transactional(readOnly = true)
    public TodayGoalsSummaryResponse getTodayGoals(User user) {
        ZoneId utc = ZoneId.of("UTC");
        LocalDate today = LocalDate.now(utc);
        Instant startOfDay = today.atStartOfDay(utc).toInstant();
        Instant endOfDay = today.plusDays(1).atStartOfDay(utc).toInstant();

        List<Goal> todayGoals = goalRepository.findTodaysGoals(user.getId(), startOfDay, endOfDay);
        List<GoalResponse> responses = todayGoals.stream()
                .map(GoalResponse::fromEntity)
                .collect(Collectors.toList());

        int completedCount = (int) todayGoals.stream()
                .filter(g -> g.getStatus() == GoalStatus.COMPLETED)
                .count();

        long activeGoalCount = goalRepository.countByUserIdAndStatus(user.getId(), GoalStatus.IN_PROGRESS)
                + goalRepository.countByUserIdAndStatus(user.getId(), GoalStatus.TODO);

        long overdueGoalCount = goalRepository.countOverdueGoals(user.getId(), Instant.now());

        return new TodayGoalsSummaryResponse(responses, completedCount, activeGoalCount, overdueGoalCount);
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> getActiveGoalsForUser(User user) {
        List<GoalStatus> activeStatuses = List.of(GoalStatus.TODO, GoalStatus.IN_PROGRESS);
        return goalRepository.findByUserIdAndStatusInOrderByPriorityAscCreatedAtDesc(user.getId(), activeStatuses)
                .stream()
                .map(GoalResponse::fromEntity)
                .collect(Collectors.toList());
    }

    // ─── Update ──────────────────────────────────────────────────────────────

    @Transactional
    public GoalResponse updateGoal(User user, UUID goalId, UpdateGoalRequest request) {
        Goal goal = requireGoalOwnership(user, goalId);

        // Do not allow updates on COMPLETED or CANCELLED goals
        if (goal.getStatus() == GoalStatus.COMPLETED || goal.getStatus() == GoalStatus.CANCELLED) {
            throw new IllegalStateException("Cannot update a goal in " + goal.getStatus() + " status");
        }

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            goal.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null) {
            goal.setDescription(request.getDescription().trim());
        }
        if (request.getPriority() != null) {
            goal.setPriority(request.getPriority());
        }
        if (request.isClearTargetDate()) {
            goal.setTargetDate(null);
        } else if (request.getTargetDate() != null) {
            goal.setTargetDate(request.getTargetDate());
        }
        if (request.isClearSubject()) {
            goal.setSubject(null);
        } else if (request.getSubjectId() != null) {
            Subject subject = resolveAndValidateSubjectOwnership(request.getSubjectId(), user.getId());
            goal.setSubject(subject);
        }
        if (request.getProgress() != null) {
            goal.setProgress(request.getProgress()); // auto-completes at 100
        }

        Goal saved = goalRepository.save(goal);
        return GoalResponse.fromEntity(saved);
    }

    @Transactional
    public GoalResponse updateGoalProgress(User user, UUID goalId, int progress) {
        if (progress < 0 || progress > 100) {
            throw new IllegalArgumentException("Progress must be between 0 and 100");
        }

        Goal goal = requireGoalOwnership(user, goalId);

        if (goal.getStatus() == GoalStatus.CANCELLED) {
            throw new IllegalStateException("Cannot update progress of a CANCELLED goal");
        }
        if (goal.getStatus() == GoalStatus.COMPLETED) {
            throw new IllegalStateException("Cannot update progress of an already COMPLETED goal");
        }

        goal.setProgress(progress); // auto-completes at 100, auto-sets completedAt

        // Auto-transition to IN_PROGRESS if currently TODO and progress > 0
        if (progress > 0 && goal.getStatus() == GoalStatus.TODO) {
            goal.setStatus(GoalStatus.IN_PROGRESS);
        }

        Goal saved = goalRepository.save(goal);
        return GoalResponse.fromEntity(saved);
    }

    // ─── State Transitions ────────────────────────────────────────────────────

    @Transactional
    public GoalResponse startGoal(User user, UUID goalId) {
        Goal goal = requireGoalOwnership(user, goalId);

        if (goal.getStatus() != GoalStatus.TODO) {
            throw new IllegalStateException(
                    "Cannot start a goal with status " + goal.getStatus() + ". Only TODO goals can be started.");
        }

        goal.setStatus(GoalStatus.IN_PROGRESS);
        Goal saved = goalRepository.save(goal);
        return GoalResponse.fromEntity(saved);
    }

    @Transactional
    public GoalResponse completeGoal(User user, UUID goalId) {
        Goal goal = requireGoalOwnership(user, goalId);

        if (goal.getStatus() == GoalStatus.COMPLETED) {
            throw new IllegalStateException("Goal is already COMPLETED");
        }
        if (goal.getStatus() == GoalStatus.CANCELLED) {
            throw new IllegalStateException("Cannot complete a CANCELLED goal");
        }

        goal.setStatus(GoalStatus.COMPLETED); // auto-sets progress=100 and completedAt
        Goal saved = goalRepository.save(goal);

        if (activityService != null) {
            activityService.recordActivity(
                    user,
                    null,
                    com.saathi.common.enums.ActivityEventType.GOAL_COMPLETED,
                    "Completed goal: " + saved.getTitle(),
                    saved.getId(),
                    "GOAL",
                    null
            );
        }

        return GoalResponse.fromEntity(saved);
    }

    @Transactional
    public GoalResponse cancelGoal(User user, UUID goalId) {
        Goal goal = requireGoalOwnership(user, goalId);

        if (goal.getStatus() == GoalStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel an already COMPLETED goal");
        }
        if (goal.getStatus() == GoalStatus.CANCELLED) {
            throw new IllegalStateException("Goal is already CANCELLED");
        }

        goal.setStatus(GoalStatus.CANCELLED);
        Goal saved = goalRepository.save(goal);
        return GoalResponse.fromEntity(saved);
    }

    // ─── Delete ──────────────────────────────────────────────────────────────

    @Transactional
    public void deleteGoal(User user, UUID goalId) {
        Goal goal = requireGoalOwnership(user, goalId);
        goalRepository.delete(goal);
    }

    // ─── Private Helpers ─────────────────────────────────────────────────────

    private Goal requireGoalOwnership(User user, UUID goalId) {
        return goalRepository.findByIdAndUserId(goalId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Goal not found or access denied"));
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
}
