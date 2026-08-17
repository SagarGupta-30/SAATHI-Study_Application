package com.saathi.session.service;

import com.saathi.common.enums.ParticipantStatus;
import com.saathi.common.enums.PartnerStatus;
import com.saathi.common.enums.SessionStatus;
import com.saathi.common.enums.SessionType;
import com.saathi.common.enums.SharedSessionState;
import com.saathi.partner.repository.PartnerConnectionRepository;
import com.saathi.presence.service.PresenceService;
import com.saathi.session.entity.SharedSessionParticipant;
import com.saathi.session.entity.SharedStudySession;
import com.saathi.session.entity.StudySession;
import com.saathi.session.entity.StudySessionInterval;
import com.saathi.session.repository.SharedSessionParticipantRepository;
import com.saathi.session.repository.SharedStudySessionRepository;
import com.saathi.session.repository.StudySessionIntervalRepository;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.session.shared.dto.*;
import com.saathi.subject.entity.Subject;
import com.saathi.subject.repository.SubjectRepository;
import com.saathi.user.entity.User;
import com.saathi.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SharedSessionService {

    private static final Logger log = LoggerFactory.getLogger(SharedSessionService.class);

    private final SharedStudySessionRepository sharedStudySessionRepository;
    private final SharedSessionParticipantRepository participantRepository;
    private final PartnerConnectionRepository partnerConnectionRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final StudySessionRepository studySessionRepository;
    private final StudySessionIntervalRepository intervalRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final PresenceService presenceService;
    private final com.saathi.notification.service.NotificationService notificationService;
    private final com.saathi.activity.service.ActivityService activityService;

    public SharedSessionService(
            SharedStudySessionRepository sharedStudySessionRepository,
            SharedSessionParticipantRepository participantRepository,
            PartnerConnectionRepository partnerConnectionRepository,
            SubjectRepository subjectRepository,
            UserRepository userRepository,
            StudySessionRepository studySessionRepository,
            StudySessionIntervalRepository intervalRepository,
            SimpMessagingTemplate messagingTemplate,
            @Lazy PresenceService presenceService,
            com.saathi.notification.service.NotificationService notificationService,
            com.saathi.activity.service.ActivityService activityService) {
        this.sharedStudySessionRepository = sharedStudySessionRepository;
        this.participantRepository = participantRepository;
        this.partnerConnectionRepository = partnerConnectionRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
        this.studySessionRepository = studySessionRepository;
        this.intervalRepository = intervalRepository;
        this.messagingTemplate = messagingTemplate;
        this.presenceService = presenceService;
        this.notificationService = notificationService;
        this.activityService = activityService;
    }

    // =========================================================================
    // 1. INVITATION LIFECYCLE
    // =========================================================================

    @Transactional
    public SharedStudySessionDto invitePartner(User host, StudyInvitationRequest request) {
        if (request.getPartnerId() == null) {
            throw new IllegalArgumentException("Partner ID is required");
        }
        if (request.getPartnerId().equals(host.getId())) {
            throw new IllegalArgumentException("You cannot invite yourself to a shared study session");
        }

        // 1. Verify active study partnership
        if (!partnerConnectionRepository.existsByUserIdAndPartnerIdAndStatus(host.getId(), request.getPartnerId(), PartnerStatus.ACTIVE)) {
            throw new AccessDeniedException("You can only invite active study partners to a shared study session");
        }

        User partner = userRepository.findById(request.getPartnerId())
                .orElseThrow(() -> new IllegalArgumentException("Partner user not found"));

        // 2. Validate subject ownership
        Subject subject = null;
        if (request.getSubjectId() != null) {
            subject = subjectRepository.findById(request.getSubjectId())
                    .orElseThrow(() -> new IllegalArgumentException("Subject not found"));
            if (subject.getUser() != null && !subject.getUser().getId().equals(host.getId())) {
                throw new AccessDeniedException("You can only choose subjects you own");
            }
        }

        // 3. Prevent duplicate active shared sessions for host
        Optional<SharedStudySession> activeHostSession = sharedStudySessionRepository.findFirstByHostIdAndSessionStateIn(
                host.getId(), List.of(SharedSessionState.WAITING, SharedSessionState.ACTIVE, SharedSessionState.PAUSED));
        if (activeHostSession.isPresent()) {
            throw new IllegalStateException("You already have an active or pending shared study session");
        }

        String title = "Shared Study: " + (subject != null ? subject.getName() : "Focus Session");
        int plannedDuration = request.getPlannedDurationSeconds() > 0 ? request.getPlannedDurationSeconds() : 1500;

        SharedStudySession session = new SharedStudySession(
                host,
                title,
                SessionType.POMODORO,
                plannedDuration,
                request.getObjective()
        );
        session.setSubject(subject);
        SharedStudySession savedSession = sharedStudySessionRepository.save(session);

        // Host participant (JOINED)
        SharedSessionParticipant hostParticipant = new SharedSessionParticipant(savedSession, host, ParticipantStatus.JOINED);
        participantRepository.save(hostParticipant);

        // Partner participant (INVITED)
        SharedSessionParticipant partnerParticipant = new SharedSessionParticipant(savedSession, partner, ParticipantStatus.INVITED);
        participantRepository.save(partnerParticipant);

        // Send real-time invitation event to partner
        StudyInvitationEvent event = new StudyInvitationEvent(
                savedSession.getId(),
                host.getId(),
                host.getDisplayName(),
                subject != null ? subject.getName() : "Focus Session",
                subject != null ? subject.getColorCode() : "#4F46E5",
                plannedDuration,
                request.getObjective(),
                savedSession.getCreatedAt()
        );

        try {
            messagingTemplate.convertAndSendToUser(partner.getId().toString(), "/queue/invitations", event);
        } catch (Exception e) {
            log.warn("Failed to deliver WebSocket study invitation to {}: {}", partner.getId(), e.getMessage());
        }

        if (notificationService != null) {
            notificationService.createNotification(
                    partner,
                    host,
                    com.saathi.common.enums.NotificationType.STUDY_INVITATION,
                    "Study Together Invitation",
                    host.getDisplayName() + " invited you to study " + (subject != null ? subject.getName() : "together") + ".",
                    savedSession.getId(),
                    "SHARED_STUDY_SESSION"
            );
        }

        List<SharedSessionParticipantDto> participants = List.of(
                SharedSessionParticipantDto.fromEntity(hostParticipant),
                SharedSessionParticipantDto.fromEntity(partnerParticipant)
        );

        return SharedStudySessionDto.fromEntity(savedSession, participants);
    }

    @Transactional
    public SharedStudySessionDto acceptInvitation(User partner, UUID sessionId) {
        SharedStudySession session = sharedStudySessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Shared study session not found"));

        if (session.getSessionState() != SharedSessionState.WAITING) {
            throw new IllegalStateException("Cannot accept invitation for session with state: " + session.getSessionState());
        }

        SharedSessionParticipant participant = participantRepository.findBySharedStudySessionIdAndUserId(sessionId, partner.getId())
                .orElseThrow(() -> new AccessDeniedException("You are not invited to this study session"));

        if (participant.getStatus() != ParticipantStatus.INVITED) {
            throw new IllegalStateException("Cannot accept invitation with status: " + participant.getStatus());
        }

        Instant now = Instant.now();
        participant.setStatus(ParticipantStatus.JOINED);
        participant.setJoinedAt(now);

        session.setSessionState(SharedSessionState.ACTIVE);
        session.setActualStartTime(now);
        SharedStudySession updatedSession = sharedStudySessionRepository.save(session);

        // 1. Create individual StudySession for Host
        User host = session.getHost();
        StudySession hostIndividual = new StudySession(
                host,
                session.getSubject(),
                SessionType.POMODORO,
                session.getPlannedDurationSeconds(),
                session.getObjective()
        );
        hostIndividual.setStartedAt(now);
        hostIndividual.setLastResumedAt(now);
        StudySession savedHostInd = studySessionRepository.save(hostIndividual);
        intervalRepository.save(new StudySessionInterval(savedHostInd, now));

        SharedSessionParticipant hostPart = participantRepository.findBySharedStudySessionIdAndUserId(sessionId, host.getId()).orElse(null);
        if (hostPart != null) {
            hostPart.setIndividualSession(savedHostInd);
            participantRepository.save(hostPart);
        }

        // 2. Create individual StudySession for Partner
        List<Subject> partnerSubjects = subjectRepository.findByUserId(partner.getId());
        Subject partnerSubject = partnerSubjects.isEmpty() ? null : partnerSubjects.get(0);
        StudySession partnerIndividual = new StudySession(
                partner,
                partnerSubject,
                SessionType.POMODORO,
                session.getPlannedDurationSeconds(),
                session.getObjective()
        );
        partnerIndividual.setStartedAt(now);
        partnerIndividual.setLastResumedAt(now);
        StudySession savedPartnerInd = studySessionRepository.save(partnerIndividual);
        intervalRepository.save(new StudySessionInterval(savedPartnerInd, now));

        participant.setIndividualSession(savedPartnerInd);
        participantRepository.save(participant);

        // 3. Update Presences
        if (presenceService != null) {
            presenceService.setUserStudying(host, savedHostInd.getId(), session.getSubject() != null ? session.getSubject().getName() : "Shared Study", session.getSubject() != null ? session.getSubject().getColorCode() : "#4F46E5", session.getId());
            presenceService.setUserStudying(partner, savedPartnerInd.getId(), partnerSubject != null ? partnerSubject.getName() : "Shared Study", partnerSubject != null ? partnerSubject.getColorCode() : "#4F46E5", session.getId());
        }

        List<SharedSessionParticipantDto> participantDtos = participantRepository.findBySharedStudySessionId(sessionId)
                .stream().map(SharedSessionParticipantDto::fromEntity).collect(Collectors.toList());

        SharedStudySessionDto dto = SharedStudySessionDto.fromEntity(updatedSession, participantDtos);

        // Broadcast to WebSocket topic
        broadcastSessionSync(sessionId, "STARTED", dto, partner.getId());

        return dto;
    }

    @Transactional
    public SharedStudySessionDto declineInvitation(User partner, UUID sessionId) {
        SharedStudySession session = sharedStudySessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Shared study session not found"));

        SharedSessionParticipant participant = participantRepository.findBySharedStudySessionIdAndUserId(sessionId, partner.getId())
                .orElseThrow(() -> new AccessDeniedException("You are not invited to this study session"));

        if (session.getSessionState() != SharedSessionState.WAITING) {
            throw new IllegalStateException("Cannot decline session with state: " + session.getSessionState());
        }

        participant.setStatus(ParticipantStatus.DECLINED);
        participant.setLeftAt(Instant.now());
        participantRepository.save(participant);

        session.setSessionState(SharedSessionState.CANCELLED);
        SharedStudySession updated = sharedStudySessionRepository.save(session);

        List<SharedSessionParticipantDto> participantDtos = participantRepository.findBySharedStudySessionId(sessionId)
                .stream().map(SharedSessionParticipantDto::fromEntity).collect(Collectors.toList());

        SharedStudySessionDto dto = SharedStudySessionDto.fromEntity(updated, participantDtos);
        broadcastSessionSync(sessionId, "CANCELLED", dto, partner.getId());

        return dto;
    }

    // =========================================================================
    // 2. SHARED SESSION SYNCHRONIZED CONTROLS
    // =========================================================================

    @Transactional
    public SharedStudySessionDto pauseSession(User host, UUID sessionId) {
        SharedStudySession session = getSessionAndVerifyHost(host, sessionId);

        if (session.getSessionState() != SharedSessionState.ACTIVE) {
            throw new IllegalStateException("Cannot pause a session that is not ACTIVE. Current state: " + session.getSessionState());
        }

        Instant now = Instant.now();
        session.setSessionState(SharedSessionState.PAUSED);
        session.setLastPausedAt(now);
        SharedStudySession updated = sharedStudySessionRepository.save(session);

        // Pause linked individual sessions
        List<SharedSessionParticipant> participants = participantRepository.findBySharedStudySessionId(sessionId);
        for (SharedSessionParticipant p : participants) {
            if (p.getStatus() == ParticipantStatus.JOINED && p.getIndividualSession() != null) {
                StudySession ind = p.getIndividualSession();
                if (ind.getStatus() == SessionStatus.RUNNING && ind.getLastResumedAt() != null) {
                    long seg = Duration.between(ind.getLastResumedAt(), now).getSeconds();
                    if (seg > 0) ind.setAccumulatedSeconds(ind.getAccumulatedSeconds() + (int) seg);
                    ind.setStatus(SessionStatus.PAUSED);
                    ind.setLastResumedAt(null);
                    studySessionRepository.save(ind);
                }
                if (presenceService != null) {
                    presenceService.setUserPaused(p.getUser());
                }
            }
        }

        List<SharedSessionParticipantDto> dtos = participants.stream()
                .map(SharedSessionParticipantDto::fromEntity).collect(Collectors.toList());

        SharedStudySessionDto dto = SharedStudySessionDto.fromEntity(updated, dtos);
        broadcastSessionSync(sessionId, "PAUSED", dto, host.getId());

        return dto;
    }

    @Transactional
    public SharedStudySessionDto resumeSession(User host, UUID sessionId) {
        SharedStudySession session = getSessionAndVerifyHost(host, sessionId);

        if (session.getSessionState() != SharedSessionState.PAUSED) {
            throw new IllegalStateException("Cannot resume a session that is not PAUSED. Current state: " + session.getSessionState());
        }

        Instant now = Instant.now();
        if (session.getLastPausedAt() != null) {
            long pausedSec = Duration.between(session.getLastPausedAt(), now).getSeconds();
            if (pausedSec > 0) {
                session.setTotalPausedDurationSeconds(session.getTotalPausedDurationSeconds() + (int) pausedSec);
            }
            session.setLastPausedAt(null);
        }

        session.setSessionState(SharedSessionState.ACTIVE);
        SharedStudySession updated = sharedStudySessionRepository.save(session);

        // Resume linked individual sessions
        List<SharedSessionParticipant> participants = participantRepository.findBySharedStudySessionId(sessionId);
        for (SharedSessionParticipant p : participants) {
            if (p.getStatus() == ParticipantStatus.JOINED && p.getIndividualSession() != null) {
                StudySession ind = p.getIndividualSession();
                if (ind.getStatus() == SessionStatus.PAUSED) {
                    ind.setStatus(SessionStatus.RUNNING);
                    ind.setLastResumedAt(now);
                    studySessionRepository.save(ind);
                    intervalRepository.save(new StudySessionInterval(ind, now));
                }
                if (presenceService != null) {
                    presenceService.setUserResumed(p.getUser(), ind.getSubject() != null ? ind.getSubject().getName() : "Shared Study", ind.getSubject() != null ? ind.getSubject().getColorCode() : "#4F46E5", session.getId());
                }
            }
        }

        List<SharedSessionParticipantDto> dtos = participants.stream()
                .map(SharedSessionParticipantDto::fromEntity).collect(Collectors.toList());

        SharedStudySessionDto dto = SharedStudySessionDto.fromEntity(updated, dtos);
        broadcastSessionSync(sessionId, "RESUMED", dto, host.getId());

        return dto;
    }

    @Transactional
    public SharedStudySessionDto finishSession(User host, UUID sessionId) {
        SharedStudySession session = getSessionAndVerifyHost(host, sessionId);

        if (session.getSessionState() != SharedSessionState.ACTIVE && session.getSessionState() != SharedSessionState.PAUSED) {
            throw new IllegalStateException("Cannot finish session with state: " + session.getSessionState());
        }

        Instant now = Instant.now();
        session.setSessionState(SharedSessionState.COMPLETED);
        session.setActualEndTime(now);
        SharedStudySession updated = sharedStudySessionRepository.save(session);

        List<SharedSessionParticipant> participants = participantRepository.findBySharedStudySessionId(sessionId);
        for (SharedSessionParticipant p : participants) {
            if (p.getStatus() == ParticipantStatus.JOINED) {
                p.setLeftAt(now);
                int durationSeconds = calculateDuration(p.getJoinedAt(), now, session.getTotalPausedDurationSeconds());
                p.setParticipationDurationSeconds(durationSeconds);
                p.setParticipationDurationMinutes(durationSeconds / 60);
                participantRepository.save(p);

                if (p.getIndividualSession() != null) {
                    StudySession ind = p.getIndividualSession();
                    ind.setStatus(SessionStatus.COMPLETED);
                    ind.setCompletedAt(now);
                    ind.setActualDurationSeconds(durationSeconds);
                    ind.setLastResumedAt(null);
                    studySessionRepository.save(ind);
                }

                if (presenceService != null) {
                    presenceService.setUserOnline(p.getUser());
                }
            }
        }

        List<SharedSessionParticipantDto> dtos = participantRepository.findBySharedStudySessionId(sessionId)
                .stream().map(SharedSessionParticipantDto::fromEntity).collect(Collectors.toList());

        SharedStudySessionDto dto = SharedStudySessionDto.fromEntity(updated, dtos);
        broadcastSessionSync(sessionId, "COMPLETED", dto, host.getId());

        if (activityService != null) {
            activityService.recordActivity(
                    host,
                    null,
                    com.saathi.common.enums.ActivityEventType.SHARED_SESSION_COMPLETED,
                    "Completed a shared study session.",
                    sessionId,
                    "SHARED_STUDY_SESSION",
                    null
            );
        }

        return dto;
    }

    @Transactional
    public SharedStudySessionDto leaveSession(User participantUser, UUID sessionId) {
        SharedStudySession session = sharedStudySessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Shared study session not found"));

        SharedSessionParticipant participant = participantRepository.findBySharedStudySessionIdAndUserId(sessionId, participantUser.getId())
                .orElseThrow(() -> new AccessDeniedException("You are not part of this shared session"));

        if (session.getHost().getId().equals(participantUser.getId())) {
            // Host leaving finishes the session
            return finishSession(participantUser, sessionId);
        }

        Instant now = Instant.now();
        participant.setStatus(ParticipantStatus.LEFT);
        participant.setLeftAt(now);
        int durationSeconds = calculateDuration(participant.getJoinedAt(), now, session.getTotalPausedDurationSeconds());
        participant.setParticipationDurationSeconds(durationSeconds);
        participant.setParticipationDurationMinutes(durationSeconds / 60);
        participantRepository.save(participant);

        if (participant.getIndividualSession() != null) {
            StudySession ind = participant.getIndividualSession();
            ind.setStatus(SessionStatus.COMPLETED);
            ind.setCompletedAt(now);
            ind.setActualDurationSeconds(durationSeconds);
            ind.setLastResumedAt(null);
            studySessionRepository.save(ind);
        }

        if (presenceService != null) {
            presenceService.setUserOnline(participantUser);
        }

        List<SharedSessionParticipantDto> dtos = participantRepository.findBySharedStudySessionId(sessionId)
                .stream().map(SharedSessionParticipantDto::fromEntity).collect(Collectors.toList());

        SharedStudySessionDto dto = SharedStudySessionDto.fromEntity(session, dtos);
        broadcastSessionSync(sessionId, "PARTICIPANT_LEFT", dto, participantUser.getId());

        return dto;
    }

    @Transactional(readOnly = true)
    public SharedStudySessionDto getSessionById(User user, UUID sessionId) {
        SharedStudySession session = sharedStudySessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Shared study session not found"));

        boolean isAuthorized = session.getHost().getId().equals(user.getId())
                || participantRepository.findBySharedStudySessionIdAndUserId(sessionId, user.getId()).isPresent();

        if (!isAuthorized) {
            throw new AccessDeniedException("Access denied to this shared study session");
        }

        List<SharedSessionParticipantDto> dtos = participantRepository.findBySharedStudySessionId(sessionId)
                .stream().map(SharedSessionParticipantDto::fromEntity).collect(Collectors.toList());

        return SharedStudySessionDto.fromEntity(session, dtos);
    }

    // =========================================================================
    // 3. HELPERS
    // =========================================================================

    private SharedStudySession getSessionAndVerifyHost(User host, UUID sessionId) {
        SharedStudySession session = sharedStudySessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Shared study session not found"));

        if (!session.getHost().getId().equals(host.getId())) {
            throw new AccessDeniedException("Only the host can perform this action");
        }
        return session;
    }

    private int calculateDuration(Instant start, Instant end, int totalPausedSeconds) {
        if (start == null || end == null) return 0;
        long gross = Duration.between(start, end).getSeconds();
        return (int) Math.max(0, gross - totalPausedSeconds);
    }

    private void broadcastSessionSync(UUID sessionId, String eventType, SharedStudySessionDto dto, UUID triggeredBy) {
        SharedSessionSyncEvent event = new SharedSessionSyncEvent(eventType, dto, triggeredBy);
        try {
            messagingTemplate.convertAndSend("/topic/shared-sessions/" + sessionId, event);
        } catch (Exception e) {
            log.debug("Failed to broadcast shared session event to topic: {}", e.getMessage());
        }
    }
}
