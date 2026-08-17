package com.saathi.reminder.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@EnableScheduling
public class ReminderSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(ReminderSchedulerService.class);

    private final ReminderService reminderService;

    public ReminderSchedulerService(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Scheduled(fixedRate = 60000, initialDelay = 10000)
    public void runPeriodicReminderEvaluation() {
        try {
            int sent = reminderService.evaluateAndSendReminders(Instant.now());
            if (sent > 0) {
                log.info("Dispatched {} smart reminders across users", sent);
            }
        } catch (Exception e) {
            log.error("Failed to run periodic reminder evaluation: {}", e.getMessage());
        }
    }
}
