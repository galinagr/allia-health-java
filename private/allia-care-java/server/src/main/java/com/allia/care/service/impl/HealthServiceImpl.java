package com.allia.care.service.impl;

import com.allia.care.service.HealthService;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class HealthServiceImpl implements HealthService {
    private static final Logger log = LoggerFactory.getLogger(HealthServiceImpl.class);

    private final JdbcTemplate jdbcTemplate;
    private final long startedAt = System.currentTimeMillis();

    public HealthServiceImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public ResponseEntity<Map<String, Object>> getHealthStatus() {
        long dbStart = System.currentTimeMillis();
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            long dbResponseMs = System.currentTimeMillis() - dbStart;
            long uptime = (System.currentTimeMillis() - startedAt) / 1000;
            log.info("Health check passed dbResponseMs={} uptimeSeconds={}", dbResponseMs, uptime);
            return ResponseEntity.ok(Map.of(
                "status", "healthy",
                "timestamp", Instant.now().toString(),
                "uptime", uptime,
                "database", Map.of(
                    "status", "healthy",
                    "responseTimeMs", dbResponseMs
                )
            ));
        } catch (Exception ex) {
            log.warn("Health check failed", ex);
            return ResponseEntity.status(503).body(Map.of(
                "status", "unhealthy",
                "timestamp", Instant.now().toString(),
                "database", Map.of("status", "unhealthy")
            ));
        }
    }
}
