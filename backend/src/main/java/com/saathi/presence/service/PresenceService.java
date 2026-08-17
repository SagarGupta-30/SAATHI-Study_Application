package com.saathi.presence.service;

import com.saathi.common.enums.PartnerStatus;
import com.saathi.common.enums.ScheduleVisibility;
import com.saathi.partner.entity.PartnerConnection;
import com.saathi.partner.repository.PartnerConnectionRepository;
import com.saathi.presence.dto.PresenceEvent;
import com.saathi.presence.dto.UserPresenceDto;
import com.saathi.presence.model.PresenceStatus;
import com.saathi.user.entity.User;
import com.saathi.user.entity.UserPrivacySettings;
import com.saathi.user.repository.UserPrivacySettingsRepository;
import com.saathi.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class PresenceService {

    private static final Logger log = LoggerFactory.getLogger(PresenceService.class);
    private static final String PRESENCE_KEY_PREFIX = "saathi:presence:";
    private static final String HEARTBEAT_KEY_PREFIX = "saathi:heartbeat:";
    private static final Duration HEARTBEAT_TTL = Duration.ofSeconds(60);

    private final SimpMessagingTemplate messagingTemplate;
    private final PartnerConnectionRepository partnerConnectionRepository;
    private final UserPrivacySettingsRepository privacySettingsRepository;
    private final UserRepository userRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    // Resilient in-memory fallback cache when Redis is unavailable
    private final Map<UUID, UserPresenceDto> inMemoryPresence = new ConcurrentHashMap<>();
    private final Map<UUID, Instant> inMemoryHeartbeats = new ConcurrentHashMap<>();

    public PresenceService(
            SimpMessagingTemplate messagingTemplate,
            PartnerConnectionRepository partnerConnectionRepository,
            UserPrivacySettingsRepository privacySettingsRepository,
            UserRepository userRepository,
            @Autowired(required = false) RedisTemplate<String, Object> redisTemplate) {
        this.messagingTemplate = messagingTemplate;
        this.partnerConnectionRepository = partnerConnectionRepository;
        this.privacySettingsRepository = privacySettingsRepository;
        this.userRepository = userRepository;
        this.redisTemplate = redisTemplate;
    }

    // =========================================================================
    // 1. PRESENCE STATE UPDATES
    // =========================================================================

    public void setUserOnline(User user) {
        updatePresence(user, PresenceStatus.ONLINE, null, null, null, "PRESENCE_ONLINE");
    }

    public void setUserStudying(User user, UUID sessionId, String subjectName, String subjectColor, UUID sharedSessionId) {
        updatePresence(user, PresenceStatus.STUDYING, subjectName, subjectColor, sharedSessionId, "STUDY_STARTED");
    }

    public void setUserPaused(User user) {
        UserPresenceDto current = getRawPresence(user.getId());
        String subject = current != null ? current.getCurrentSubjectName() : null;
        String color = current != null ? current.getCurrentSubjectColor() : null;
        UUID sharedId = current != null ? current.getSharedSessionId() : null;
        updatePresence(user, PresenceStatus.PAUSED, subject, color, sharedId, "STUDY_PAUSED");
    }

    public void setUserResumed(User user, String subjectName, String subjectColor, UUID sharedSessionId) {
        updatePresence(user, PresenceStatus.STUDYING, subjectName, subjectColor, sharedSessionId, "STUDY_RESUMED");
    }

    public void setUserOffline(User user) {
        updatePresence(user, PresenceStatus.OFFLINE, null, null, null, "PRESENCE_OFFLINE");
    }

    public void setUserOfflineById(UUID userId) {
        userRepository.findById(userId).ifPresent(this::setUserOffline);
    }

    public void refreshHeartbeat(User user) {
        Instant now = Instant.now();
        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(HEARTBEAT_KEY_PREFIX + user.getId(), now.toString(), HEARTBEAT_TTL);
            } catch (Exception e) {
                log.warn("Redis heartbeat write failed, using in-memory fallback: {}", e.getMessage());
                inMemoryHeartbeats.put(user.getId(), now.plus(HEARTBEAT_TTL));
            }
        } else {
            inMemoryHeartbeats.put(user.getId(), now.plus(HEARTBEAT_TTL));
        }

        // If currently offline in cache, mark online
        UserPresenceDto curr = getRawPresence(user.getId());
        if (curr == null || curr.getStatus() == PresenceStatus.OFFLINE) {
            setUserOnline(user);
        }
    }

    // =========================================================================
    // 2. PRESENCE QUERIES WITH PRIVACY FILTERING
    // =========================================================================

    public UserPresenceDto getPresenceForViewer(UUID targetUserId, User viewer) {
        UserPresenceDto raw = getRawPresence(targetUserId);
        if (raw == null) {
            User target = userRepository.findById(targetUserId).orElse(null);
            return new UserPresenceDto(
                    targetUserId,
                    target != null ? target.getDisplayName() : "User",
                    PresenceStatus.OFFLINE,
                    Instant.now(),
                    null,
                    null,
                    null
            );
        }

        // Check privacy
        if (!viewer.getId().equals(targetUserId)) {
            UserPrivacySettings privacy = privacySettingsRepository.findByUserId(targetUserId)
                    .orElse(null);
            if (privacy != null && privacy.getSessionVisibility() == ScheduleVisibility.PRIVATE) {
                // Mask studying/paused status and subject details
                PresenceStatus safeStatus = (raw.getStatus() == PresenceStatus.STUDYING || raw.getStatus() == PresenceStatus.PAUSED)
                        ? PresenceStatus.ONLINE
                        : raw.getStatus();
                return new UserPresenceDto(
                        raw.getUserId(),
                        raw.getDisplayName(),
                        safeStatus,
                        raw.getLastSeen(),
                        null,
                        null,
                        null
                );
            }
        }

        return raw;
    }

    public List<UserPresenceDto> getPartnersPresence(User user) {
        List<PartnerConnection> connections = partnerConnectionRepository.findByUserIdAndStatusOrderByEstablishedAtDesc(
                user.getId(), PartnerStatus.ACTIVE);

        return connections.stream()
                .map(c -> getPresenceForViewer(c.getPartner().getId(), user))
                .collect(Collectors.toList());
    }

    // =========================================================================
    // 3. INTERNAL HELPERS
    // =========================================================================

    private void updatePresence(User user, PresenceStatus status, String subjectName, String subjectColor, UUID sharedSessionId, String eventType) {
        Instant now = Instant.now();
        UserPresenceDto presence = new UserPresenceDto(
                user.getId(),
                user.getDisplayName(),
                status,
                now,
                subjectName,
                subjectColor,
                sharedSessionId
        );

        // Store in Redis & Memory
        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(PRESENCE_KEY_PREFIX + user.getId(), presence);
                if (status != PresenceStatus.OFFLINE) {
                    redisTemplate.opsForValue().set(HEARTBEAT_KEY_PREFIX + user.getId(), now.toString(), HEARTBEAT_TTL);
                } else {
                    redisTemplate.delete(HEARTBEAT_KEY_PREFIX + user.getId());
                }
            } catch (Exception e) {
                log.warn("Redis presence write failed, using in-memory cache: {}", e.getMessage());
            }
        }
        inMemoryPresence.put(user.getId(), presence);
        if (status != PresenceStatus.OFFLINE) {
            inMemoryHeartbeats.put(user.getId(), now.plus(HEARTBEAT_TTL));
        } else {
            inMemoryHeartbeats.remove(user.getId());
        }

        // Broadcast to active connected partners with privacy guards
        broadcastToPartners(user, presence, eventType);
    }

    private void broadcastToPartners(User user, UserPresenceDto presence, String eventType) {
        List<PartnerConnection> connections = partnerConnectionRepository.findByUserIdAndStatusOrderByEstablishedAtDesc(
                user.getId(), PartnerStatus.ACTIVE);

        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(user.getId()).orElse(null);
        boolean isSessionPrivate = privacy != null && privacy.getSessionVisibility() == ScheduleVisibility.PRIVATE;

        for (PartnerConnection conn : connections) {
            User partner = conn.getPartner();
            PresenceEvent event;
            if (isSessionPrivate) {
                PresenceStatus safeStatus = (presence.getStatus() == PresenceStatus.STUDYING || presence.getStatus() == PresenceStatus.PAUSED)
                        ? PresenceStatus.ONLINE
                        : presence.getStatus();
                event = new PresenceEvent(
                        eventType,
                        user.getId(),
                        user.getDisplayName(),
                        safeStatus,
                        null,
                        null,
                        null
                );
            } else {
                event = new PresenceEvent(
                        eventType,
                        user.getId(),
                        user.getDisplayName(),
                        presence.getStatus(),
                        presence.getCurrentSubjectName(),
                        presence.getCurrentSubjectColor(),
                        presence.getSharedSessionId()
                );
            }

            try {
                messagingTemplate.convertAndSendToUser(partner.getId().toString(), "/queue/presence", event);
            } catch (Exception e) {
                log.debug("WebSocket presence dispatch to user {} failed: {}", partner.getId(), e.getMessage());
            }
        }

        // Also broadcast general event on /topic/presence
        try {
            PresenceEvent publicEvent = isSessionPrivate
                    ? new PresenceEvent(eventType, user.getId(), user.getDisplayName(), PresenceStatus.ONLINE, null, null, null)
                    : new PresenceEvent(eventType, user.getId(), user.getDisplayName(), presence.getStatus(), presence.getCurrentSubjectName(), presence.getCurrentSubjectColor(), presence.getSharedSessionId());
            messagingTemplate.convertAndSend("/topic/presence", publicEvent);
        } catch (Exception e) {
            log.debug("WebSocket public presence dispatch failed: {}", e.getMessage());
        }
    }

    private UserPresenceDto getRawPresence(UUID userId) {
        if (redisTemplate != null) {
            try {
                Object obj = redisTemplate.opsForValue().get(PRESENCE_KEY_PREFIX + userId);
                if (obj instanceof UserPresenceDto dto) {
                    return dto;
                }
            } catch (Exception e) {
                log.debug("Redis presence read failed: {}", e.getMessage());
            }
        }
        return inMemoryPresence.get(userId);
    }
}
