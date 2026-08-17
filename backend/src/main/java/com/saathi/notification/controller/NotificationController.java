package com.saathi.notification.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.notification.dto.NotificationDto;
import com.saathi.notification.dto.UnreadCountDto;
import com.saathi.notification.service.NotificationService;
import com.saathi.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<NotificationDto>>> getNotifications(
            @AuthenticationPrincipal User user,
            @RequestParam(name = "unread", defaultValue = "false") boolean unreadOnly,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<NotificationDto> notifications = notificationService.getUserNotifications(
                user, unreadOnly, PageRequest.of(page, safeSize));
        return ResponseEntity.ok(ApiResponse.success(notifications, "Notifications retrieved successfully"));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<UnreadCountDto>> getUnreadCount(@AuthenticationPrincipal User user) {
        UnreadCountDto unreadCount = notificationService.getUnreadCount(user);
        return ResponseEntity.ok(ApiResponse.success(unreadCount, "Unread count retrieved successfully"));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationDto>> markAsRead(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        NotificationDto notification = notificationService.markAsRead(user, id);
        return ResponseEntity.ok(ApiResponse.success(notification, "Notification marked as read"));
    }

    @PostMapping("/read-all")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllAsRead(@AuthenticationPrincipal User user) {
        int count = notificationService.markAllAsRead(user);
        return ResponseEntity.ok(ApiResponse.success(Map.of("markedReadCount", count), "All notifications marked as read"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        notificationService.deleteNotification(user, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Notification deleted successfully"));
    }
}
