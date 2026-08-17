package com.saathi.partner.service;

import com.saathi.common.enums.PartnerStatus;
import com.saathi.common.enums.RequestStatus;
import com.saathi.common.enums.ScheduleVisibility;
import com.saathi.common.enums.SessionStatus;
import com.saathi.goal.repository.GoalRepository;
import com.saathi.partner.dto.*;
import com.saathi.partner.entity.PartnerConnection;
import com.saathi.partner.entity.PartnerRequest;
import com.saathi.partner.repository.PartnerConnectionRepository;
import com.saathi.partner.repository.PartnerRequestRepository;
import com.saathi.schedule.dto.DailyScheduleResponse;
import com.saathi.schedule.dto.DailyScheduleSummaryResponse;
import com.saathi.schedule.dto.DailyScheduleWithMetricsResponse;
import com.saathi.schedule.service.ScheduleService;
import com.saathi.session.entity.StudySession;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.subject.dto.SubjectDto;
import com.saathi.subject.repository.SubjectRepository;
import com.saathi.user.entity.User;
import com.saathi.user.entity.UserPrivacySettings;
import com.saathi.user.repository.UserPrivacySettingsRepository;
import com.saathi.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PartnerService {

    private final PartnerConnectionRepository partnerConnectionRepository;
    private final PartnerRequestRepository partnerRequestRepository;
    private final UserRepository userRepository;
    private final UserPrivacySettingsRepository privacySettingsRepository;
    private final SubjectRepository subjectRepository;
    private final GoalRepository goalRepository;
    private final StudySessionRepository studySessionRepository;
    private final ScheduleService scheduleService;
    private final com.saathi.notification.service.NotificationService notificationService;
    private final com.saathi.activity.service.ActivityService activityService;

    public PartnerService(
            PartnerConnectionRepository partnerConnectionRepository,
            PartnerRequestRepository partnerRequestRepository,
            UserRepository userRepository,
            UserPrivacySettingsRepository privacySettingsRepository,
            SubjectRepository subjectRepository,
            GoalRepository goalRepository,
            StudySessionRepository studySessionRepository,
            ScheduleService scheduleService,
            com.saathi.notification.service.NotificationService notificationService,
            com.saathi.activity.service.ActivityService activityService) {
        this.partnerConnectionRepository = partnerConnectionRepository;
        this.partnerRequestRepository = partnerRequestRepository;
        this.userRepository = userRepository;
        this.privacySettingsRepository = privacySettingsRepository;
        this.subjectRepository = subjectRepository;
        this.goalRepository = goalRepository;
        this.studySessionRepository = studySessionRepository;
        this.scheduleService = scheduleService;
        this.notificationService = notificationService;
        this.activityService = activityService;
    }

    // =========================================================================
    // 1. USER SEARCH
    // =========================================================================

    @Transactional(readOnly = true)
    public Page<UserSearchResponse> searchUsers(User currentUser, String query, Pageable pageable) {
        if (query == null || query.trim().isEmpty()) {
            return Page.empty(pageable);
        }

        Page<User> usersPage = userRepository.searchUsers(currentUser.getId(), query.trim(), pageable);

        return usersPage.map(u -> {
            String status = "NONE";
            UUID requestId = null;

            if (partnerConnectionRepository.existsByUserIdAndPartnerIdAndStatus(currentUser.getId(), u.getId(), PartnerStatus.ACTIVE)) {
                status = "CONNECTED";
            } else {
                Optional<PartnerRequest> sentReq = partnerRequestRepository.findFirstBySenderIdAndReceiverIdAndStatus(
                        currentUser.getId(), u.getId(), RequestStatus.PENDING);
                if (sentReq.isPresent()) {
                    status = "REQUEST_SENT";
                    requestId = sentReq.get().getId();
                } else {
                    Optional<PartnerRequest> recvReq = partnerRequestRepository.findFirstBySenderIdAndReceiverIdAndStatus(
                            u.getId(), currentUser.getId(), RequestStatus.PENDING);
                    if (recvReq.isPresent()) {
                        status = "REQUEST_RECEIVED";
                        requestId = recvReq.get().getId();
                    }
                }
            }

            return new UserSearchResponse(
                    u.getId(),
                    u.getDisplayName(),
                    u.getFirstName(),
                    u.getLastName(),
                    u.getInstitution(),
                    u.getProfileImageUrl(),
                    status,
                    requestId
            );
        });
    }

    // =========================================================================
    // 2. PARTNER REQUEST LIFECYCLE
    // =========================================================================

    @Transactional
    public PartnerRequestResponse sendRequest(User sender, SendPartnerRequest request) {
        if (request.getUserId() == null) {
            throw new IllegalArgumentException("Target user ID is required");
        }
        if (request.getUserId().equals(sender.getId())) {
            throw new IllegalArgumentException("You cannot send a study partner request to yourself");
        }

        User receiver = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("Target user not found"));

        // Check if already active partners
        if (partnerConnectionRepository.existsByUserIdAndPartnerIdAndStatus(sender.getId(), receiver.getId(), PartnerStatus.ACTIVE)) {
            throw new IllegalStateException("You are already connected as study partners with this user");
        }

        // Check if pending request exists in either direction
        Optional<PartnerRequest> pendingOpt = partnerRequestRepository.findPendingBetweenUsers(sender.getId(), receiver.getId(), RequestStatus.PENDING);
        if (pendingOpt.isPresent()) {
            throw new IllegalStateException("A pending study partner request already exists with this user");
        }

        PartnerRequest partnerRequest = new PartnerRequest(sender, receiver);
        PartnerRequest saved = partnerRequestRepository.save(partnerRequest);

        if (notificationService != null) {
            notificationService.createNotification(
                    receiver,
                    sender,
                    com.saathi.common.enums.NotificationType.PARTNER_REQUEST,
                    "New Study Partner Request",
                    sender.getDisplayName() + " sent you a study partner request.",
                    saved.getId(),
                    "PARTNER_REQUEST"
            );
        }

        return PartnerRequestResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<PartnerRequestResponse> getIncomingRequests(User user) {
        return partnerRequestRepository.findByReceiverIdAndStatusOrderByCreatedAtDesc(user.getId(), RequestStatus.PENDING)
                .stream()
                .map(PartnerRequestResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PartnerRequestResponse> getOutgoingRequests(User user) {
        return partnerRequestRepository.findBySenderIdAndStatusOrderByCreatedAtDesc(user.getId(), RequestStatus.PENDING)
                .stream()
                .map(PartnerRequestResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public PartnerSummaryResponse acceptRequest(User receiver, UUID requestId) {
        PartnerRequest req = partnerRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Partner request not found"));

        if (!req.getReceiver().getId().equals(receiver.getId())) {
            throw new IllegalArgumentException("You are not authorized to accept this request");
        }
        if (req.getStatus() != RequestStatus.PENDING) {
            throw new IllegalStateException("Cannot accept a partner request with status: " + req.getStatus());
        }

        req.setStatus(RequestStatus.ACCEPTED);
        partnerRequestRepository.save(req);

        User sender = req.getSender();
        Instant now = Instant.now();

        // 1. Establish connection Sender -> Receiver
        PartnerConnection connSender = partnerConnectionRepository.findFirstByUserIdAndPartnerId(sender.getId(), receiver.getId())
                .orElse(new PartnerConnection(sender, receiver));
        connSender.setStatus(PartnerStatus.ACTIVE);
        connSender.setEstablishedAt(now);
        partnerConnectionRepository.save(connSender);

        // 2. Establish connection Receiver -> Sender
        PartnerConnection connReceiver = partnerConnectionRepository.findFirstByUserIdAndPartnerId(receiver.getId(), sender.getId())
                .orElse(new PartnerConnection(receiver, sender));
        connReceiver.setStatus(PartnerStatus.ACTIVE);
        connReceiver.setEstablishedAt(now);
        PartnerConnection savedReceiverConn = partnerConnectionRepository.save(connReceiver);

        if (notificationService != null) {
            notificationService.createNotification(
                    sender,
                    receiver,
                    com.saathi.common.enums.NotificationType.PARTNER_ACCEPTED,
                    "Study Partner Request Accepted",
                    receiver.getDisplayName() + " accepted your study partner request.",
                    req.getId(),
                    "PARTNER_ACCEPTED"
            );
        }

        if (activityService != null) {
            activityService.recordActivity(
                    receiver,
                    sender,
                    com.saathi.common.enums.ActivityEventType.PARTNER_CONNECTED,
                    "Connected with study partner " + sender.getDisplayName(),
                    null,
                    "PARTNER",
                    null
            );
            activityService.recordActivity(
                    sender,
                    receiver,
                    com.saathi.common.enums.ActivityEventType.PARTNER_CONNECTED,
                    "Connected with study partner " + receiver.getDisplayName(),
                    null,
                    "PARTNER",
                    null
            );
        }

        return PartnerSummaryResponse.fromEntity(savedReceiverConn);
    }

    @Transactional
    public PartnerRequestResponse rejectRequest(User receiver, UUID requestId) {
        PartnerRequest req = partnerRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Partner request not found"));

        if (!req.getReceiver().getId().equals(receiver.getId())) {
            throw new IllegalArgumentException("You are not authorized to reject this request");
        }
        if (req.getStatus() != RequestStatus.PENDING) {
            throw new IllegalStateException("Cannot reject a partner request with status: " + req.getStatus());
        }

        req.setStatus(RequestStatus.REJECTED);
        PartnerRequest saved = partnerRequestRepository.save(req);
        return PartnerRequestResponse.fromEntity(saved);
    }

    @Transactional
    public PartnerRequestResponse cancelRequest(User sender, UUID requestId) {
        PartnerRequest req = partnerRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Partner request not found"));

        if (!req.getSender().getId().equals(sender.getId())) {
            throw new IllegalArgumentException("You are not authorized to cancel this request");
        }
        if (req.getStatus() != RequestStatus.PENDING) {
            throw new IllegalStateException("Cannot cancel a partner request with status: " + req.getStatus());
        }

        req.setStatus(RequestStatus.CANCELLED);
        PartnerRequest saved = partnerRequestRepository.save(req);
        return PartnerRequestResponse.fromEntity(saved);
    }

    // =========================================================================
    // 3. PARTNERS MANAGEMENT
    // =========================================================================

    @Transactional(readOnly = true)
    public List<PartnerSummaryResponse> getPartners(User user) {
        return partnerConnectionRepository.findByUserIdAndStatusOrderByEstablishedAtDesc(user.getId(), PartnerStatus.ACTIVE)
                .stream()
                .map(PartnerSummaryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public void removePartner(User user, UUID partnerId) {
        // Disconnect both directions
        partnerConnectionRepository.findByUserIdAndPartnerIdAndStatus(user.getId(), partnerId, PartnerStatus.ACTIVE)
                .ifPresent(c -> {
                    c.setStatus(PartnerStatus.REMOVED);
                    partnerConnectionRepository.save(c);
                });

        partnerConnectionRepository.findByUserIdAndPartnerIdAndStatus(partnerId, user.getId(), PartnerStatus.ACTIVE)
                .ifPresent(c -> {
                    c.setStatus(PartnerStatus.REMOVED);
                    partnerConnectionRepository.save(c);
                });
    }

    // =========================================================================
    // 4. PRIVACY-AWARE PARTNER DETAIL & STATS & SCHEDULE
    // =========================================================================

    @Transactional(readOnly = true)
    public PartnerDetailResponse getPartnerDetail(User user, UUID partnerId) {
        PartnerConnection conn = partnerConnectionRepository.findByUserIdAndPartnerIdAndStatus(user.getId(), partnerId, PartnerStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Study partner connection not found or access denied"));

        User partner = conn.getPartner();
        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(partner.getId())
                .orElse(new UserPrivacySettings(partner));

        PartnerDetailResponse dto = new PartnerDetailResponse();
        dto.setUserId(partner.getId());
        dto.setDisplayName(partner.getDisplayName());
        dto.setFirstName(partner.getFirstName());
        dto.setLastName(partner.getLastName());
        dto.setInstitution(partner.getInstitution());
        dto.setProfileImageUrl(partner.getProfileImageUrl());
        dto.setEstablishedAt(conn.getEstablishedAt());
        dto.setConnectionStatus("ACTIVE");

        dto.setScheduleVisibility(privacy.getScheduleVisibility().name());
        dto.setSessionVisibility(privacy.getSessionVisibility().name());
        dto.setStatsVisibility(privacy.getStatsVisibility().name());

        // Subjects
        List<SubjectDto> subjects = subjectRepository.findByUserId(partner.getId())
                .stream()
                .map(SubjectDto::fromEntity)
                .collect(Collectors.toList());
        dto.setSubjects(subjects);

        // Stats (if permitted)
        if (privacy.getStatsVisibility() != ScheduleVisibility.PRIVATE) {
            LocalDate today = LocalDate.now();
            ZoneId utc = ZoneId.of("UTC");
            Instant startOfDay = today.atStartOfDay(utc).toInstant();

            int todayFocusSeconds = studySessionRepository.sumActualDurationSecondsByUserAndCompletedAtAfter(partner.getId(), startOfDay);
            int completedSessions = studySessionRepository.countCompletedSessionsByUserAndCompletedAtAfter(partner.getId(), startOfDay);
            int completedGoals = (int) goalRepository.countByUserIdAndStatus(partner.getId(), com.saathi.common.enums.GoalStatus.COMPLETED);

            DailyScheduleSummaryResponse schedSummary = scheduleService.getDailySummary(partner, today);

            dto.setTodayFocusSeconds(todayFocusSeconds);
            dto.setTodayCompletedSessions(completedSessions);
            dto.setTodayCompletedGoals(completedGoals);
            dto.setTodayAdherencePercentage(schedSummary.getAdherencePercentage());
        }

        // Live study status (if permitted)
        if (privacy.getSessionVisibility() != ScheduleVisibility.PRIVATE) {
            Optional<StudySession> activeOpt = studySessionRepository.findFirstByUserIdAndStatusIn(
                    partner.getId(), List.of(SessionStatus.RUNNING, SessionStatus.PAUSED));
            if (activeOpt.isPresent()) {
                dto.setStudyStatus("STUDYING");
                dto.setCurrentSubjectName(activeOpt.get().getSubject().getName());
            } else {
                dto.setStudyStatus("OFFLINE");
            }
        } else {
            dto.setStudyStatus("PRIVATE");
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public List<DailyScheduleResponse> getPartnerSchedule(User user, UUID partnerId, LocalDate date) {
        verifyActivePartnership(user.getId(), partnerId);

        User partner = userRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("Partner user not found"));

        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(partner.getId())
                .orElse(new UserPrivacySettings(partner));

        if (privacy.getScheduleVisibility() == ScheduleVisibility.PRIVATE) {
            throw new AccessDeniedException("This partner's schedule is set to private");
        }

        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        DailyScheduleWithMetricsResponse response = scheduleService.getDailyScheduleForDate(partner, targetDate);
        return response.getSchedules();
    }

    @Transactional(readOnly = true)
    public DailyScheduleSummaryResponse getPartnerTodayStats(User user, UUID partnerId) {
        verifyActivePartnership(user.getId(), partnerId);

        User partner = userRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("Partner user not found"));

        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(partner.getId())
                .orElse(new UserPrivacySettings(partner));

        if (privacy.getStatsVisibility() == ScheduleVisibility.PRIVATE) {
            throw new AccessDeniedException("This partner's study statistics are set to private");
        }

        return scheduleService.getDailySummary(partner, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public PartnerStudyStatusResponse getPartnerStudyStatus(User user, UUID partnerId) {
        verifyActivePartnership(user.getId(), partnerId);

        User partner = userRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("Partner user not found"));

        UserPrivacySettings privacy = privacySettingsRepository.findByUserId(partner.getId())
                .orElse(new UserPrivacySettings(partner));

        if (privacy.getSessionVisibility() == ScheduleVisibility.PRIVATE) {
            return new PartnerStudyStatusResponse(partnerId, "PRIVATE", null, null);
        }

        Optional<StudySession> activeOpt = studySessionRepository.findFirstByUserIdAndStatusIn(
                partner.getId(), List.of(SessionStatus.RUNNING, SessionStatus.PAUSED));

        if (activeOpt.isPresent()) {
            StudySession session = activeOpt.get();
            return new PartnerStudyStatusResponse(
                    partnerId,
                    "STUDYING",
                    session.getSubject().getName(),
                    session.getStartedAt()
            );
        }

        return new PartnerStudyStatusResponse(partnerId, "OFFLINE", null, null);
    }

    private void verifyActivePartnership(UUID userId, UUID partnerId) {
        if (!partnerConnectionRepository.existsByUserIdAndPartnerIdAndStatus(userId, partnerId, PartnerStatus.ACTIVE)) {
            throw new AccessDeniedException("You are not connected as active study partners with this user");
        }
    }
}
