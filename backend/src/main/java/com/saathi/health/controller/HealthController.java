package com.saathi.health.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.health.dto.HealthResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    private final DataSource dataSource;
    private final StringRedisTemplate redisTemplate;

    public HealthController(
            DataSource dataSource,
            @Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.dataSource = dataSource;
        this.redisTemplate = redisTemplate;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<HealthResponse>> checkHealth() {
        HealthResponse health = new HealthResponse(
                "UP",
                "saathi-backend",
                "1.0.0",
                Instant.now().toString()
        );

        return ResponseEntity.ok(ApiResponse.success(health, "Saathi backend is operational"));
    }

    @GetMapping("/ready")
    public ResponseEntity<ApiResponse<Map<String, Object>>> checkReadiness() {
        Map<String, Object> details = new HashMap<>();
        boolean dbHealthy = false;
        boolean redisHealthy = false;

        // 1. Database Check (Critical)
        try (Connection conn = dataSource.getConnection()) {
            dbHealthy = conn.isValid(2);
            details.put("database", dbHealthy ? "UP" : "DOWN");
        } catch (Exception e) {
            log.error("Readiness check: Database connection failed: {}", e.getMessage());
            details.put("database", "DOWN");
        }

        // 2. Redis Check (Non-critical, degrades gracefully)
        if (redisTemplate != null) {
            try {
                RedisConnection connection = redisTemplate.getConnectionFactory() != null
                        ? redisTemplate.getConnectionFactory().getConnection()
                        : null;
                if (connection != null) {
                    String pong = connection.ping();
                    redisHealthy = "PONG".equalsIgnoreCase(pong);
                    connection.close();
                }
                details.put("redis", redisHealthy ? "UP" : "DEGRADED");
            } catch (Exception e) {
                log.warn("Readiness check: Redis ping failed (operating in graceful fallback): {}", e.getMessage());
                details.put("redis", "DEGRADED");
            }
        } else {
            details.put("redis", "NOT_CONFIGURED (IN_MEMORY_FALLBACK)");
        }

        details.put("timestamp", Instant.now().toString());

        if (!dbHealthy) {
            details.put("status", "NOT_READY");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiResponse.error("Database connection unavailable", details));
        }

        String overallStatus = (redisTemplate == null || redisHealthy) ? "READY" : "DEGRADED_READY";
        details.put("status", overallStatus);
        return ResponseEntity.ok(ApiResponse.success(details, "Saathi backend readiness check passed"));
    }
}
