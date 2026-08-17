package com.saathi.activity.service;

import com.saathi.activity.dto.ActivityEventDto;
import com.saathi.activity.entity.ActivityEvent;
import com.saathi.activity.repository.ActivityEventRepository;
import com.saathi.common.enums.ActivityEventType;
import com.saathi.common.enums.PartnerStatus;
import com.saathi.common.enums.ScheduleVisibility;
import com.saathi.partner.repository.PartnerConnectionRepository;
import com.saathi.user.entity.User;
import com.saathi.user.entity.UserPrivacySettings;
import com.saathi.user.repository.UserPrivacySettingsRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ActivityService {

    private final ActivityEventRepository activityEventRepository;
    private final PartnerConnectionRepository partnerConnectionRepository;
    private final UserPrivacySettingsRepository privacySettingsRepository;

    public ActivityService(
            ActivityEventRepository activityEventRepository,
            PartnerConnectionRepository partnerConnectionRepository,
            UserPrivacySettingsRepository privacySettingsRepository) {
        this.activityEventRepository = activityEventRepository;
        this.partnerConnectionRepository = partnerConnectionRepository;
        this.privacySettingsRepository = privacySettingsRepository;
    }

    @Transactional
    public ActivityEventDto recordActivity(
            User user,
            User actor,
            ActivityEventType type,
            String description,
            UUID entityId,
            String entityType,
            String metadata) {
        // 1. Deduplication guard
        if (entityId != null && activityEventRepository.existsByUserIdAndEventTypeAndEntityId(user.getId(), type, entityId)) {
            return null; // Already recorded for this entity
        }

        if (type == ActivityEventType.STREAK_MILESTONE && metadata != null
                && activityEventRepository.existsByUserIdAndEventTypeAndMetadata(user.getId(), type, metadata)) {
            return null; // Streak milestone already recorded
        }

        // 2. Persist new activity event
        ActivityEvent event = new ActivityEvent(user, actor, type, description, entityId, entityType, metadata);
        ActivityEvent saved = activityEventRepository.save(event);
        return ActivityEventDto.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public Page<ActivityEventDto> getUserActivity(
            User user,
            ActivityEventType eventType,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable) {
        if (eventType != null) {
            return activityEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(user.getId(), eventType, pageable)
                    .map(ActivityEventDto::fromEntity);
        }

        if (startDate != null && endDate != null) {
            ZoneId zone = getUserZoneId(user);
            Instant start = startDate.atStartOfDay(zone).toInstant();
            Instant end = endDate.plusDays(1).atStartOfDay(zone).toInstant();
            return activityEventRepository.findByUserIdAndCreatedAtBetweenOrderByCreatedAtDesc(user.getId(), start, end, pageable)
                    .map(ActivityEventDto::fromEntity);
        }

        return activityEventRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable)
                .map(ActivityEventDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<ActivityEventDto> getRecentActivities(User user, int limit) {
        List<ActivityEvent> events = limit <= 5
                ? activityEventRepository.findTop5ByUserIdOrderByCreatedAtDesc(user.getId())
                : activityEventRepository.findTop10ByUserIdOrderByCreatedAtDesc(user.getId());
        return events.stream().map(ActivityEventDto::fromEntity).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<ActivityEventDto> getPartnerActivity(User viewer, UUID partnerId, Pageable pageable) {
        if (!partnerConnectionRepository.existsByUserIdAndPartnerIdAndStatus(viewer.getId(), partnerId, PartnerStatus.ACTIVE)) {
            throw new AccessDeniedException("You can only access activity of active study partners");
        }

        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(partnerId).orElse(null);
        Page<ActivityEvent> events = activityEventRepository.findByUserIdOrderByCreatedAtDesc(partnerId, pageable);

        return events.map(e -> sanitizePartnerEvent(e, privacy));
    }

    private ActivityEventDto sanitizePartnerEvent(ActivityEvent e, UserPrivacySettings privacy) {
        ActivityEventDto dto = ActivityEventDto.fromEntity(e);
        if (privacy == null) return dto;

        // Mask focus sessions if sessionVisibility is PRIVATE
        if (privacy.getSessionVisibility() == ScheduleVisibility.PRIVATE) {
            if (e.getEventType() == ActivityEventType.FOCUS_SESSION_COMPLETED || e.getEventType() == ActivityEventType.SHARED_SESSION_COMPLETED) {
                dto.setDescription("Completed a study session.");
                dto.setMetadata(null);
            }
        }

        // Mask schedule blocks if scheduleVisibility is PRIVATE
        if (privacy.getScheduleVisibility() == ScheduleVisibility.PRIVATE) {
            if (e.getEventType() == ActivityEventType.SCHEDULE_COMPLETED || e.getEventType() == ActivityEventType.SCHEDULE_SKIPPED) {
                dto.setDescription("Completed a planned schedule block.");
                dto.setMetadata(null);
            }
        }

        return dto;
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
