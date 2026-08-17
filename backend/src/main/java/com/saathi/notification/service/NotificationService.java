package com.saathi.notification.service;

import com.saathi.common.enums.NotificationType;
import com.saathi.notification.dto.NotificationDto;
import com.saathi.notification.dto.UnreadCountDto;
import com.saathi.notification.entity.Notification;
import com.saathi.notification.repository.NotificationRepository;
import com.saathi.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(
            NotificationRepository notificationRepository,
            @Autowired(required = false) SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public NotificationDto createNotification(
            User recipient,
            User actor,
            NotificationType type,
            String title,
            String message,
            UUID referenceId,
            String referenceType) {
        return createNotification(recipient, actor, type, title, message, referenceId, referenceType, null);
    }

    @Transactional
    public NotificationDto createNotification(
            User recipient,
            User actor,
            NotificationType type,
            String title,
            String message,
            UUID referenceId,
            String referenceType,
            String reminderKey) {
        if (reminderKey != null && notificationRepository.existsByUserIdAndReminderKey(recipient.getId(), reminderKey)) {
            return null; // Idempotent duplicate check
        }

        Notification notification = new Notification(recipient, type, title, message);
        notification.setActor(actor);
        notification.setReferenceId(referenceId);
        notification.setReferenceType(referenceType);
        notification.setReminderKey(reminderKey);

        Notification saved = notificationRepository.save(notification);
        NotificationDto dto = NotificationDto.fromEntity(saved);

        // Real-Time WebSocket Push (best-effort, non-blocking)
        if (messagingTemplate != null) {
            try {
                messagingTemplate.convertAndSendToUser(
                        recipient.getId().toString(),
                        "/queue/notifications",
                        dto
                );
            } catch (Exception e) {
                log.warn("Failed to dispatch WebSocket notification to user {}: {}", recipient.getId(), e.getMessage());
            }
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public Page<NotificationDto> getUserNotifications(User user, boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(user.getId(), pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);
        return page.map(NotificationDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public UnreadCountDto getUnreadCount(User user) {
        long count = notificationRepository.countByUserIdAndIsReadFalse(user.getId());
        return new UnreadCountDto(count);
    }

    @Transactional
    public NotificationDto markAsRead(User user, UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Notification not found with id: " + notificationId));

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }

        return NotificationDto.fromEntity(notification);
    }

    @Transactional
    public int markAllAsRead(User user) {
        return notificationRepository.markAllAsReadForUser(user.getId(), Instant.now());
    }

    @Transactional
    public void deleteNotification(User user, UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Notification not found with id: " + notificationId));
        notificationRepository.delete(notification);
    }
}
