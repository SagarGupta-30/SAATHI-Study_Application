package com.saathi.database;

import com.saathi.common.enums.*;
import com.saathi.goal.entity.Goal;
import com.saathi.goal.repository.GoalRepository;
import com.saathi.partner.entity.PartnerConnection;
import com.saathi.partner.repository.PartnerConnectionRepository;
import com.saathi.schedule.entity.DailySchedule;
import com.saathi.schedule.repository.DailyScheduleRepository;
import com.saathi.session.entity.StudySession;
import com.saathi.session.repository.StudySessionRepository;
import com.saathi.subject.entity.Subject;
import com.saathi.subject.repository.SubjectRepository;
import com.saathi.user.entity.User;
import com.saathi.user.entity.UserPrivacySettings;
import com.saathi.user.repository.UserPrivacySettingsRepository;
import com.saathi.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DatabaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserPrivacySettingsRepository userPrivacySettingsRepository;

    @Autowired
    private PartnerConnectionRepository partnerConnectionRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private GoalRepository goalRepository;

    @Autowired
    private DailyScheduleRepository dailyScheduleRepository;

    @Autowired
    private StudySessionRepository studySessionRepository;

    @Test
    @DisplayName("Verify Spring Context, Flyway Migrations, and JPA Validation Bootstrap")
    void contextLoadsAndFlywayExecutes() {
        assertNotNull(userRepository);
        assertNotNull(subjectRepository);
    }

    @Test
    @DisplayName("Verify User Creation and Privacy Settings Mapping")
    void testUserAndPrivacySettingsPersistence() {
        User user = new User("student@example.com", "hash_12345", "Alex", "Morgan", "AlexM");
        user.setInstitution("State University");
        User savedUser = userRepository.save(user);

        assertNotNull(savedUser.getId());
        assertEquals("student@example.com", savedUser.getEmail());

        UserPrivacySettings privacy = new UserPrivacySettings(savedUser);
        privacy.setScheduleVisibility(ScheduleVisibility.PARTNERS_ONLY);
        UserPrivacySettings savedPrivacy = userPrivacySettingsRepository.save(privacy);

        assertNotNull(savedPrivacy.getId());
        assertEquals(ScheduleVisibility.PARTNERS_ONLY, savedPrivacy.getScheduleVisibility());
    }

    @Test
    @DisplayName("Verify Partner Connection Relationship and Uniqueness")
    void testPartnerConnectionPersistence() {
        User user1 = userRepository.save(new User("user1@example.com", "hash1", "User", "One", "UserOne"));
        User user2 = userRepository.save(new User("user2@example.com", "hash2", "User", "Two", "UserTwo"));

        PartnerConnection connection = new PartnerConnection(user1, user2);
        PartnerConnection savedConnection = partnerConnectionRepository.save(connection);

        assertNotNull(savedConnection.getId());
        assertEquals(PartnerStatus.ACTIVE, savedConnection.getStatus());

        Optional<PartnerConnection> fetched = partnerConnectionRepository.findByUserIdAndPartnerId(user1.getId(), user2.getId());
        assertTrue(fetched.isPresent());
    }

    @Test
    @DisplayName("Verify Subject, Goal, Daily Schedule, and Study Session Domain Chain")
    void testFullStudyDomainChain() {
        // 1. Create User
        User user = userRepository.save(new User("learner@saathi.org", "hash_pass", "Sam", "Taylor", "SamT"));

        // 2. Create Subject
        Subject subject = new Subject(user, "Advanced Algorithms", "CS401", SubjectCategory.ACADEMIC);
        subject.setColorCode("#6366F1");
        Subject savedSubject = subjectRepository.save(subject);
        assertNotNull(savedSubject.getId());

        // 3. Create Goal
        Goal goal = new Goal(user, "Master Graph Algorithms", savedSubject, Instant.now().plusSeconds(86400 * 7));
        goal.setPriority(GoalPriority.HIGH);
        Goal savedGoal = goalRepository.save(goal);
        assertNotNull(savedGoal.getId());

        // 4. Create Daily Schedule
        DailySchedule schedule = new DailySchedule(user, LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(10, 30), "Graph Traversal Focus");
        schedule.setSubject(savedSubject);
        DailySchedule savedSchedule = dailyScheduleRepository.save(schedule);
        assertNotNull(savedSchedule.getId());

        // 5. Create Study Session
        StudySession session = new StudySession(user, savedSubject, 90, SessionType.POMODORO);
        session.setGoal(savedGoal);
        session.setDailySchedule(savedSchedule);
        session.setActualDurationMinutes(85);
        session.setStatus(SessionStatus.COMPLETED);
        StudySession savedSession = studySessionRepository.save(session);

        assertNotNull(savedSession.getId());
        assertEquals(SessionStatus.COMPLETED, savedSession.getStatus());
        assertEquals(85, savedSession.getActualDurationMinutes());
    }
}
